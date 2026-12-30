// 'Diff Check' stage'inin govdesi: her servis icin "build gerekli mi?" kararini verir ve
// DO_<SERVIS> env'ine yazar. Hicbir serviste degisiklik yoksa PULL_EXISTING=1: deploy yine
// de yapilir (compose degisiklikleri icin), build atlanir.
//
// Baseline GIT_PREVIOUS_SUCCESSFUL_COMMIT degil, Nexus'taki imajin commit label'idir
// (bkz. imageRevisionChanged). tagCheckStage'den SONRA cagrilmalidir:
//   stage('Diff Check') { steps { diffCheckStage() } }
def call(Map config = [:]) {
    def bar = '═' * 60
    echo """
╔${bar}╗
║  🔍  Diff Kontrolü (imaj commit'i ↔ HEAD)
╚${bar}╝"""

    boolean force = env.FORCE_REBUILD?.toString() == 'true'
    boolean useExisting = env.USE_EXISTING_IMAGE?.toString() == 'true'
    env.PULL_EXISTING = '0'
    def servicesFile = config.servicesFile ?: (env.SERVICES_FILE?.trim() ?: 'services.yml')
    def servicesConfig = readYaml file: servicesFile
    def keyOf = { svc -> svc.name?.trim()?.toUpperCase() }

    if (useExisting) {
        servicesConfig.services.each { svc -> env."DO_${keyOf(svc)}" = '0' }
        env.PULL_EXISTING = '1'
        echo "♻️ USE_EXISTING_IMAGE=true → diff olsa bile build/push atlanacak, mevcut imaj çekilecek."
    } else {
        servicesConfig.services.each { svc ->
            def key = keyOf(svc)
            def exists = env."TAG_EXISTS_${key}" == '1'
            if (force || !exists) {
                env."DO_${key}" = '1'
                echo "🔨 [${svc.name}]: Tag yok veya FORCE_REBUILD aktif → build yapılacak"
            } else {
                def changed = imageRevisionChanged([
                    imageName   : svc.image_name ?: svc.name,
                    version     : env.VERSION,
                    path        : svc.path,
                    paths       : svc.diff_paths,
                    nexusUrl    : env.NEXUS_REGISTRY_URL ?: env.NEXUS_URL,
                    registryPath: env.REGISTRY_PATH
                ])
                env."DO_${key}" = changed ? '1' : '0'
                echo "🔍 [${svc.name}]: Tag mevcut → imajın commit'ine göre diff, değişiklik ${changed ? 'VAR' : 'YOK'}"
            }
        }
        if (servicesConfig.services.every { env."DO_${keyOf(it)}" == '0' }) {
            env.PULL_EXISTING = '1'
            echo "♻️ Hiçbir serviste değişiklik yok → build atlanacak, mevcut imajlarla deploy edilecek."
        }
    }

    echo """
╔${bar}╗
║  🔁  Final Karar
╚${bar}╝"""
    servicesConfig.services.each { svc ->
        def buildOlacak = env."DO_${keyOf(svc)}" == '1'
        echo "  - ${svc.name}: ${buildOlacak ? 'Build yapılacak' : 'Tag mevcut ve değişiklik yok → atlanacak'}"
    }
}
