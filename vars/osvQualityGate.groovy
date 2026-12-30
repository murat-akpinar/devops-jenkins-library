// Not skalası (iyiden kötüye): A → B → C → D → F
// osvQualityGate(env.APP, 'C')  →  A,B,C geçer; D,F durdurur
// osvQualityGate(env.APP, 'D')  →  A,B,C,D geçer; sadece F durdurur

def call(String projectName, String grade = 'C') {
    def CFG           = globalConfig()
    def dockerScanHost = CFG.DOCKERSCAN_HOST
    def sshUser       = CFG.DOCKERSCAN_SSH_USER
    def dashboardPort = CFG.DOCKERSCAN_BACKEND_PORT
    def dashboardUrl  = "http://${dockerScanHost}:${dashboardPort}"
    def gradeOrder    = [A: 1, B: 2, C: 3, D: 4, F: 5]
    def retryCount    = 12
    def retryDelay    = 10

    grade = grade.toUpperCase()
    if (!gradeOrder.containsKey(grade)) {
        error "❌ Geçersiz grade: '${grade}'. Geçerli değerler: A, B, C, D, F"
    }

    def bar = '═' * 60
    echo """
╔${bar}╗
║  🔎  OSV-Scanner Quality Gate Kontrol Ediliyor
╚${bar}╝
  📦 Proje     : ${projectName}
  🏅 Eşik      : ${grade}
  🌐 Dashboard : ${dashboardUrl}"""

    def t0 = System.currentTimeMillis()

    def responseText = ''
    for (int attempt = 1; attempt <= retryCount; attempt++) {
        // Önce sorgula, sonra bekle. Önceki sürümde sleep döngünün basindaydi ve sonuc
        // hazir olsa bile her gate koşulsuz olarak retryDelay kadar bekliyordu.
        if (attempt > 1) { sleep(retryDelay) }
        responseText = sh(
            script: "ssh -o StrictHostKeyChecking=accept-new ${sshUser}@${dockerScanHost} \"curl -sf 'http://localhost:${dashboardPort}/api/osv?project=${projectName}'\" || true",
            returnStdout: true
        ).trim()
        if (responseText && responseText != '[]') {
            echo "  ┌─ [${attempt}/${retryCount}] API yanıtı alındı"
            echo "  └─ ✅ Dashboard yanıt verdi"
            break
        }
        echo "  ⏳ (${attempt}/${retryCount}) Tarama sonuçları bekleniyor..."
    }

    if (!responseText || responseText == '[]') {
        def elapsed = ((System.currentTimeMillis() - t0) / 1000).toInteger()
        echo """
╔${bar}╗
║  ❌  OSV Quality Gate Başarısız  (${elapsed}s)
╚${bar}╝
  🔴 Hata : '${projectName}' için tarama kaydı bulunamadı"""
        error "❌ OSV tarama kaydı bulunamadı (proje adı yukarıdaki kutuda). Tarama başarıyla tamamlandı mı?"
    }

    // /api/osv flat array döner: [{projectName, serviceName, tag, totalVulns, sources[]}, ...]
    def allScans = readJSON text: responseText
    def scans = allScans

        // API ?project=X ile sorgulanıyor ve dönen dizi tüm taramaları içerebiliyor.
        // Filtrelenmezse bir kez kötü not almış ESKİ bir tag sonraki tüm build'leri
        // sınırsız süre fail ettirir. Bu build'in tag'ine ait kayıt varsa yalnızca onlar
        // değerlendirilir; yoksa (API zaten yalnızca son taramayi döndürüyorsa) eskisi
        // gibi tamamı kullanılır — iki API davranışında da doğru çalışır.
        def currentTag = env.VERSION?.trim()
        if (currentTag) {
            def matching = allScans.findAll { it?.tag == currentTag }
            if (matching) {
                scans = matching
                echo "  🏷️  Tag filtresi: ${currentTag} (${matching.size()}/${allScans.size()} kayıt)"
            } else {
                echo "  ⚠️  '${currentTag}' tag'ine ait kayıt yok → tüm kayıtlar değerlendiriliyor"
            }
        }

    def worstGrade = 'A'


    // Dashboard aynı (servis, tag) için birden fazla kayıt tutabiliyor: her yeni koşu bir
    // kayıt daha ekliyor. Hepsi değerlendirilirse ESKİ bir koşunun sonucu da nota giriyor
    // (örneğin taramanın patladığı bir kosudan kalan "0 bulgu" kaydı). Servis başına
    // yalnızca SON kayıt alınır; kayıtlar zaman damgasi taşıyorsa ona göre, taşımıyorsa
    // dizideki son görünüme göre.
    def latestByService = [:]
    scans.each { sc ->
        def svcKey = (sc?.serviceName ?: '?').toString()
        def prev = latestByService[svcKey]
        if (prev == null) {
            latestByService[svcKey] = sc
        } else {
            def a = (sc?.timestamp ?: sc?.scannedAt ?: sc?.date ?: '').toString()
            def b = (prev?.timestamp ?: prev?.scannedAt ?: prev?.date ?: '').toString()
            latestByService[svcKey] = (a && b) ? ((a >= b) ? sc : prev) : sc
        }
    }
    if (latestByService.size() < scans.size()) {
        echo "  ♻️  Mükerrer kayıt: ${scans.size()} → ${latestByService.size()} (servis başına son tarama)"
    }
    scans = latestByService.values() as List

    echo "  ┌─ Servis Raporları"
    scans.each { scan ->
        def svcVulns = scan.totalVulns ?: 0
        def svcGrade = computeOsvGrade(svcVulns)
        if (gradeOrder[svcGrade] > gradeOrder[worstGrade]) {
            worstGrade = svcGrade
        }
        echo "  │  ${(scan.serviceName ?: '?').padRight(20)} [${scan.tag}]  zafiyet: ${svcVulns}  → ${svcGrade}"
    }

    echo """  └─ Özet
     📊 Proje Notu : ${worstGrade}
     🎯 Eşik Notu  : ${grade}"""

    def elapsed = ((System.currentTimeMillis() - t0) / 1000).toInteger()
    if (gradeOrder[worstGrade] <= gradeOrder[grade] && env.OSV_SCAN_FAILED == '1') {
        // Yalnızca OSV_SOFT_FAIL=true iken buraya gelinir; false'ta build tarama adımında durur.
        echo """
╔${bar}╗
║  ⚠️  OSV Quality Gate DOĞRULANMADI  (${elapsed}s)
╚${bar}╝
  🟡 Bu build'in taraması çalışmadı; ${worstGrade} notu ESKİ bir kayda ait olabilir.
  ℹ️ OSV_SOFT_FAIL=true olduğu için build devam ediyor."""
    } else if (gradeOrder[worstGrade] <= gradeOrder[grade]) {
        echo """
╔${bar}╗
║  ✅  OSV Quality Gate Geçti  (${elapsed}s)
╚${bar}╝
  📊 Proje Notu : ${worstGrade}  ≤  Eşik : ${grade}"""
    } else {
        echo """
╔${bar}╗
║  ❌  OSV Quality Gate Başarısız  (${elapsed}s)
╚${bar}╝
  🔴 Proje Notu : ${worstGrade}  >  Eşik : ${grade}"""
        error "⛔ OSV Quality Gate başarısız — Proje notu: ${worstGrade}, Eşik: ${grade}"
    }
}

// totalVulns sayısına göre harf notu (frontend ile aynı eşikler)
def computeOsvGrade(int vulns) {
    if (vulns == 0)  return 'A'
    if (vulns <= 2)  return 'B'
    if (vulns <= 5)  return 'C'
    if (vulns <= 9)  return 'D'
    return 'F'
}
