// servicePath tek bir yol ya da yol listesi olabilir. Herhangi biri değişmişse 1 döner.
//
// options.failOpen — baseline (önceki başarılı commit) yoksa ne yapılacağı:
//   false (varsayılan) → 0 döner, yani "değişiklik yok". Geriye dönük uyumlu davranış.
//   true               → 1 döner, yani "bilinmiyor, güvenli tarafta kal ve build et".
// Varsayılanın 0 olması aslında ters yönde güvenli: ilk build'de ya da
// GIT_PREVIOUS_SUCCESSFUL_COMMIT yokken "hiçbir şey değişmedi" denir ve hiçbir servis
// deploy edilmez. Fonksiyonu doğrudan kullanan pipeline'lar failOpen: true vermelidir
// (diffCheckStage / imageRevisionChanged bunu zaten yapıyor). Varsayılan bilerek değiştirilmedi — kırıcı olurdu.
//
// options.labelBaseline — false verilirse aşağıdaki otomatik label baseline'ı devre dışı
// kalır ve prevCommit kullanılır (imageRevisionChanged kendi içinden böyle çağırır).
def call(servicePath, String prevCommit, String currCommit, Map options = [:]) {
    def failOpen = (options.failOpen?.toString() == 'true')
    def paths = ((servicePath instanceof Collection) ? servicePath : [servicePath])
        .collect { it?.toString()?.trim() }
        .findAll { it }

    // Yol hiç verilmediyse otomatik label baseline'ı denenmez: '.' ile başka bir servisin
    // imajı eşleşip yanlış baseline seçilebilirdi.
    def pathsGiven = !paths.isEmpty()

    // Yol verilmediğinde önceki sürümdeki davranış korunur: tüm repo kontrol edilir
    if (!paths) {
        paths = ['.']
    }

    // Diff Check'ten gelen çağrıda baseline otomatik olarak imajın commit label'ına çevrilir;
    // prevCommit (GIT_PREVIOUS_SUCCESSFUL_COMMIT) yok sayılır. Sebep: aynı tag tekrar
    // seçildiğinde (test-v1.0 → test-v2.0 → test-v1.0) son başarılı build başka bir tag'e
    // aittir, aradaki değişiklikler kaçar ve eski imaj deploy edilir. Jenkinsfile'lara
    // dokunmadan düzelsin diye burada: servis, services dosyasında bu path'e sahip TEK
    // servis olarak bulunur. Bulunamazsa (ör. services dosyası env.SERVICES_FILE'da değil,
    // ya da aynı path'i iki servis paylaşıyor) eski davranış sürer.
    if (pathsGiven && options.labelBaseline?.toString() != 'false') {
        def svc = labelBaselineService(paths)
        if (svc) {
            return imageRevisionChanged([
                imageName   : svc.image_name ?: svc.name,
                version     : env.VERSION,
                path        : svc.path?.toString()?.trim(),
                paths       : paths,
                nexusUrl    : env.NEXUS_URL,
                registryPath: env.REGISTRY_PATH
            ]) ? 1 : 0
        }
    }

    if (!prevCommit?.trim() || !currCommit?.trim()) {
        return failOpen ? 1 : 0
    }

    def prevOk = (sh(script: "git cat-file -e ${prevCommit}^{commit}", returnStatus: true) == 0)
    def currOk = (sh(script: "git cat-file -e ${currCommit}^{commit}", returnStatus: true) == 0)

    if (!prevOk || !currOk) {
        return failOpen ? 1 : 0
    }

    // "--remote" ile checkout edilen submodule path'leri, superproject'in gitlink pointer'ı hiç
    // bump'lanmadan da kendi reposunda yeni commit alabilir. Bu yüzden submodule path'ler için
    // superproject diff'i yerine, submodule'ün şu anki (checkout edilmiş) HEAD'i superproject'te
    // en son PİNLENMİŞ SHA ile karşılaştırılır — pointer bump şart değildir.

    // .gitmodules'te tanımlı submodule path'leri. Checkout edilmemiş bir submodule'de
    // '<path>/.git' olmadığı için isSubmodule false dönüyor ve path sıradan dizin gibi
    // superproject diff'ine giriyordu: pointer bump'lanmamışsa "değişiklik yok" denip servis
    // hiç build edilmiyordu. Artık bu durum bilinmeyen kabul edilip güvenli tarafta kalınıyor.
    def declaredSubmodules = []
    if (fileExists('.gitmodules')) {
        declaredSubmodules = sh(
            script: "git config --file .gitmodules --get-regexp '^submodule\\..*\\.path\$' | awk '{print \$2}' || true",
            returnStdout: true
        ).trim().readLines().collect { it.trim() }.findAll { it }
    }

    for (p in paths) {
        def escaped = p.replace("'", "'\\''")
        def isSubmodule = (sh(script: "test -f '${escaped}/.git'", returnStatus: true) == 0)

        if (!isSubmodule && declaredSubmodules.contains(p)) {
            echo "⚠️ [${p}] .gitmodules'te submodule olarak tanımlı ama checkout edilmemiş → değişti kabul edildi"
            return 1
        }

        if (isSubmodule) {
            def pinnedSha = sh(script: "git ls-tree ${prevCommit} -- '${escaped}' | awk '{print \$3}'", returnStdout: true).trim()
            if (!pinnedSha) {
                return 1 // superproject'te bu path prevCommit'te yoktu (yeni eklenmiş/rename) → değişti say
            }
            def pinnedKnown = (sh(script: "git -C '${escaped}' cat-file -e ${pinnedSha}^{commit}", returnStatus: true) == 0)
            if (!pinnedKnown) {
                return 1 // eski SHA submodule'de yoksa güvenli tarafta kal, değişti say
            }
            if (sh(script: "git -C '${escaped}' diff --quiet ${pinnedSha} HEAD", returnStatus: true) != 0) {
                return 1
            }
        } else {
            if (sh(script: "git diff --quiet ${prevCommit}..${currCommit} -- '${escaped}'", returnStatus: true) != 0) {
                return 1
            }
        }
    }

    return 0
}

// services dosyasında diff yolları `paths` ile birebir aynı olan tek servis; yoksa null.
// Jenkinsfile'lar checkDiff'e ya `svc.diff_paths ?: svc.path` ya da yalnızca `svc.path`
// geçiyor → ikisi de eşleşme sayılır.
def labelBaselineService(List paths) {
    if (!env.VERSION?.trim() || !env.NEXUS_URL?.trim() || !env.REGISTRY_PATH?.trim()) {
        return null
    }
    def file = env.SERVICES_FILE?.trim() ?: 'services.yml'
    if (!fileExists(file)) {
        echo "ℹ️ checkDiff: ${file} yok (env.SERVICES_FILE tanımlayın) → baseline GIT_PREVIOUS_SUCCESSFUL_COMMIT"
        return null
    }
    def norm = { v -> (((v instanceof Collection) ? v : [v]).collect { it?.toString()?.trim() }.findAll { it }) as Set }
    def wanted = paths as Set
    def matches = (readYaml(file: file)?.services ?: []).findAll { s ->
        s?.path && !(s.path instanceof Collection) && ((norm(s.diff_paths ?: s.path) == wanted) || (norm(s.path) == wanted))
    }
    if (matches.size() != 1) {
        echo "ℹ️ checkDiff: ${paths.join(', ')} için ${file}'da ${matches.size()} servis eşleşti → baseline GIT_PREVIOUS_SUCCESSFUL_COMMIT"
        return null
    }
    return matches[0]
}
