// 'Initialize' stage'inin gövdesi: sürümü belirler, build'i etiketler, globalConfig ve services.yml
// değerlerini sonraki stage'lerin okuduğu env değişkenlerine yazar. İLK stage olmalıdır:
//   stage('Initialize') { steps { initializeStage() } }
//
// Okuduğu parametreler: VERSION_TAG, ENVIRONMENT
// Yazdığı env:
//   VERSION                                          ← VERSION_TAG (boşsa test-v1.0)
//   NEXUS_URL, NEXUS_REGISTRY_URL, REGISTRY_PATH,
//   NEXUS_CREDENTIAL_ID, SONAR_SERVER,
//   HARBOR_REGISTRY, HARBOR_CREDENTIAL_ID            ← globalConfig()
//   APP                                              ← services.yml app_name
//   GLOBAL_TARGETS, GLOBAL_SSH_USER, GLOBAL_SSH_PORT ← services.yml environments.<ENVIRONMENT>
//
// VERSION'ı Jenkinsfile'da environment{} içinde TANIMLAMAYIN: orada tanımlanan değer
// env.VERSION = ... ile ezilemiyor.
def call(Map config = [:]) {
    env.VERSION = (params.VERSION_TAG ?: '').trim() ?: 'test-v1.0'
    // error() kontrollerinden ÖNCE: o kontrolden düşen build de etiketli görünsün.
    buildLabel()

    def CFG = globalConfig()
    env.NEXUS_URL            = CFG.NEXUS_URL
    env.NEXUS_REGISTRY_URL   = CFG.NEXUS_REGISTRY_URL ?: CFG.NEXUS_URL
    env.REGISTRY_PATH        = CFG.REGISTRY_PATH
    env.SONAR_SERVER         = CFG.SONAR_SERVER
    env.NEXUS_CREDENTIAL_ID  = CFG.NEXUS_CREDENTIAL_ID ?: 'Nexus_Credentials'
    env.HARBOR_CREDENTIAL_ID = CFG.HARBOR_CREDENTIAL_ID ?: ''
    // Harbor registry adresi: HOST/PROJECT
    def harborHost = (CFG.HARBOR_URL ?: '').trim().replaceAll('^https?://', '')
    def harborPath = (CFG.HARBOR_REGISTRY_PATH ?: '').trim()
    env.HARBOR_REGISTRY = (harborHost && harborPath) ? "${harborHost}/${harborPath}" : ''

    def servicesFile = config.servicesFile ?: (env.SERVICES_FILE?.trim() ?: 'services.yml')
    if (!fileExists(servicesFile)) {
        error "❌ ${servicesFile} dosyası bulunamadı!"
    }
    def servicesConfig = readYaml file: servicesFile
    if (!servicesConfig.app_name) {
        error "❌ ${servicesFile} içinde 'app_name' tanımlı değil!"
    }
    env.APP = servicesConfig.app_name

    def envConfig = servicesConfig.environments?."${params.ENVIRONMENT}"
    if (!envConfig) {
        error "❌ '${params.ENVIRONMENT}' ortamı ${servicesFile} içinde tanımlı değil!"
    }
    env.GLOBAL_TARGETS = (envConfig.deploy_targets ?: []).collect { it.toString().trim() }.join(',')
    // Tanımlı değilse boş bırakılır; varsayılanı deployAllServices / runTestsInContainer belirler.
    env.GLOBAL_SSH_PORT = envConfig.ssh_port?.toString() ?: ''
    env.GLOBAL_SSH_USER = envConfig.ssh_user?.toString() ?: ''

    echo """  🏷️ Sürüm    : ${env.VERSION}
  📦 Uygulama : ${env.APP}
  🌍 Ortam    : ${params.ENVIRONMENT}
  🖥️ Hedefler : ${env.GLOBAL_TARGETS}"""
}
