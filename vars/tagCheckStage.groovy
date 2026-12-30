// 'Tag Check on Nexus' stage'inin govdesi: services.yml'deki her servisin <imaj>:<VERSION>
// tag'i Nexus'ta var mi diye bakar, sonucu TAG_EXISTS_<SERVIS> env'ine yazar.
//
// Gövde kütüphanede: mantık değişikliği Jenkinsfile'lara dokunmadan dağılır. Kullanım:
//   stage('Tag Check on Nexus') { steps { tagCheckStage() } }
//
// Okudugu env: VERSION, NEXUS_URL, REGISTRY_PATH, NEXUS_CREDENTIAL_ID, SERVICES_FILE, FORCE_REBUILD,
// USE_EXISTING_IMAGE (parametreler env'e 'true'/'false' string olarak gelir).
def call(Map config = [:]) {
    def bar = '═' * 60
    echo """
╔${bar}╗
║  🗂️  Tag Kontrolü (Nexus)
╚${bar}╝
  🏷️ Aranan tag : ${env.VERSION}"""

    if (env.FORCE_REBUILD?.toString() == 'true') {
        echo "🔁 FORCE_REBUILD aktif, tag kontrolü atlandı."
        return
    }

    def servicesFile = config.servicesFile ?: (env.SERVICES_FILE?.trim() ?: 'services.yml')
    def servicesConfig = readYaml file: servicesFile
    def tagExistsMap = [:]
    servicesConfig.services.each { svc ->
        def key = svc.name?.trim()?.toUpperCase()
        def imageName = svc.image_name ?: svc.name
        def exists = checkTagOnNexus(imageName, env.VERSION, env.NEXUS_URL, env.REGISTRY_PATH, env.NEXUS_CREDENTIAL_ID ?: '')
        tagExistsMap[key] = exists ? '1' : '0'
        echo "  🗂️ [${svc.name}]: ${exists ? 'VAR' : 'YOK'}"
    }
    tagExistsMap.each { key, value -> env."TAG_EXISTS_${key}" = value }

    if (env.USE_EXISTING_IMAGE?.toString() == 'true' && !tagExistsMap.every { it.value == '1' }) {
        error "⛔ USE_EXISTING_IMAGE=true seçili fakat bazı tag'ler bulunamadı."
    }
}
