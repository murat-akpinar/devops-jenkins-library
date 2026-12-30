// Bir servis, ŞU AN <version> tag'ini taşıyan imajın build edildiği commit'ten bu yana
// değişti mi? Baseline `GIT_PREVIOUS_SUCCESSFUL_COMMIT` DEĞİL, imaja basılmış
// 'org.opencontainers.image.revision' label'ıdır.
//
// NİÇİN VAR — iki durumda `GIT_PREVIOUS_SUCCESSFUL_COMMIT` yanlış baseline'dır:
//
//  1) Tag tekrar kullanımı: hafta 1 test-v1.0 (commit A), hafta 2 test-v2.0 (B), hafta 3
//     yine test-v1.0 (C). Son başarılı build B olduğu için diff B..C'ye bakar; yalnızca
//     A..B arasında değişen servis "değişiklik YOK" sayılır ve Nexus'taki A imajı deploy
//     edilir — hafta 2'nin değişiklikleri sessizce kaybolur. Label baseline'ı A'dır,
//     diff A..C'ye bakar.
//  2) `git submodule update --remote`: superproject'in gitlink pointer'ı bump'lanmaz,
//     `checkDiff`'in submodule dalı bayat SHA ile karşılaştırır ve her build "değişti" der.
//
// Diff Check'te `checkDiff(prev, curr)` yerine bunu kullanın. Normal dizinlerde asıl diff
// yine `checkDiff` ile yapılır (path listesi + submodule kuralları aynen geçerli); burada
// değişen tek şey baseline commit'idir.
//
// Kullanım:
//   def changed = imageRevisionChanged([
//       imageName   : svc.image_name ?: svc.name,
//       version     : env.VERSION,
//       path        : svc.path,          // build context; label bu path'ten üretilir
//       paths       : svc.diff_paths,    // opsiyonel: diff'te izlenecek yollar (yoksa path)
//       nexusRegistryUrl: env.NEXUS_REGISTRY_URL,
//       registryPath: env.REGISTRY_PATH
//   ])
//
// true döner (= build et) şu durumlarda:
//   - imajda label yok → bu özelliği devreye aldıktan sonraki İLK BUILD'de her servis
//     bir kez build edilir; sonraki build'lerden itibaren atlama çalışır
//   - label'daki commit bu klonda/submodule'de bulunamıyor
//   - gerçekten değişiklik var
def call(Map config) {
    def imageName = config.imageName
    def version = config.version
    def path = config.path?.toString()?.trim()
    def nexusRegistryUrl = config.nexusRegistryUrl ?: env.NEXUS_REGISTRY_URL ?: config.nexusUrl
    def registryPath = config.registryPath
    def labelKey = config.labelKey ?: 'org.opencontainers.image.revision'
    def credentialId = config.credentialId
    def paths = ((config.paths instanceof Collection) ? config.paths : [config.paths])
        .collect { it?.toString()?.trim() }
        .findAll { it }
    if (!paths) {
        paths = [path]
    }

    if (!imageName?.toString()?.trim() || !version?.toString()?.trim() || !path) {
        echo "⚠️ imageRevisionChanged: imageName/version/path eksik → değişti kabul edildi"
        return true
    }

    def builtSha = imageLabelOnNexus(imageName.toString(), version.toString(), labelKey, nexusRegistryUrl, registryPath, credentialId)
    if (!builtSha) {
        echo "ℹ️ [${imageName}:${version}] imajda '${labelKey}' label'ı yok → değişti kabul edildi"
        return true
    }

    def escaped = path.replace("'", "'\\''")
    def isSubmodule = (sh(script: "test -f '${escaped}/.git'", returnStatus: true) == 0)

    if (isSubmodule) {
        // Label submodule'ün commit'ini taşır; submodule dışındaki diff_paths için
        // superproject baseline'ı yok → karşılaştırılamaz, güvenli tarafta kal.
        def bare = { p -> p.replaceAll('/+$', '') } // 'api' ile 'api/' aynı yol
        def extra = paths.findAll { bare(it) != bare(path) }
        if (extra) {
            echo "ℹ️ [${path}] submodule servisinde ek diff_paths (${extra.join(', ')}) label ile karşılaştırılamaz → değişti kabul edildi"
            return true
        }
        def currentSha = servicePathRevision(path)
        if (!currentSha) {
            echo "⚠️ [${path}] mevcut commit okunamadı → değişti kabul edildi"
            return true
        }
        if (builtSha == currentSha) {
            return false
        }
        // Label submodule'ün kendi commit'ini taşır → karşılaştırma submodule reposunda.
        if (sh(script: "git -C '${escaped}' cat-file -e ${builtSha}^{commit}", returnStatus: true) != 0) {
            echo "ℹ️ [${path}] label'daki commit ${builtSha.take(8)} submodule klonunda yok → değişti kabul edildi"
            return true
        }
        return sh(script: "git -C '${escaped}' diff --quiet ${builtSha} HEAD", returnStatus: true) != 0
    }

    // Normal dizin: label superproject commit'ini taşır. Diff checkDiff'e bırakılır — path
    // listesi, diff_paths içindeki submodule'ler ve checkout edilmemiş submodule kuralı
    // tek yerde kalsın. SHA eşitliği kısayolu bilerek yok: diff_paths'te `--remote` ile
    // ilerleyen bir submodule varsa superproject HEAD aynı kalırken içerik değişmiş olabilir.
    if (sh(script: "git cat-file -e ${builtSha}^{commit}", returnStatus: true) != 0) {
        echo "ℹ️ [${path}] label'daki commit ${builtSha.take(8)} bu klonda yok (shallow clone?) → değişti kabul edildi"
        return true
    }
    return checkDiff(paths, builtSha, 'HEAD', [failOpen: true, labelBaseline: false]) == 1
}
