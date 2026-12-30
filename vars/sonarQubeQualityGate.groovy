def call(Map config = [:]) {
    // Analiz USE_EXISTING_IMAGE'da atlanıyor; gate'in bekleyeceği sonuç olmadığı için o da atlanır.
    if (env.USE_EXISTING_IMAGE?.toString() == 'true') {
        echo "⏭️ USE_EXISTING_IMAGE aktif → SonarQube Quality Gate atlandı."
        return
    }
    // Analiz PULL_EXISTING=1'de atlanıyor (bkz. sonarQubeAnalysis) → beklenecek sonuç yok.
    if (env.PULL_EXISTING == '1') {
        echo "⏭️ Hiçbir serviste değişiklik yok (PULL_EXISTING=1) → SonarQube Quality Gate atlandı."
        return
    }
    def bar = '═' * 60
    // Webhook hiç gelmezse adım süresiz asılı kalırdı; yalnızca job seviyesindeki timeout
    // kurtarırdı (örnek Jenkinsfile'da 19999 sn ~ 5,5 saat) ve o süre boyunca bir executor
    // tutuluyordu.
    def timeoutMinutes = config.timeoutMinutes ?: 10
    echo """
╔${bar}╗
║  🎯  SonarQube Quality Gate Kontrol Ediliyor
╚${bar}╝
  ⏳ Sonuç bekleniyor..."""

    def t0 = System.currentTimeMillis()
    def result = null
    timeout(time: timeoutMinutes, unit: 'MINUTES') {
        result = waitForQualityGate()
    }
    def elapsed = ((System.currentTimeMillis() - t0) / 1000).toInteger()

    if (result.status != 'OK') {
        echo """
╔${bar}╗
║  ❌  SonarQube Quality Gate Başarısız  (${elapsed}s)
╚${bar}╝
  🔴 Durum : ${result.status}"""
        error "⛔ SonarQube Quality Gate başarısız: ${result.status}"
    } else {
        echo """
╔${bar}╗
║  ✅  SonarQube Quality Gate Geçti  (${elapsed}s)
╚${bar}╝
  🟢 Durum : ${result.status}"""
    }
}
