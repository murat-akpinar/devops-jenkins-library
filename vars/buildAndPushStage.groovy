// 'Build & Push Services' stage'inin govdesi: Diff Check'in DO_<SERVIS> bayragi '1' olan
// servisleri services.yml'deki alanlariyla (dockerfile, target, env_file, build_args, push_latest)
// build edip Nexus'a push eder:
//   stage('Build & Push Services') { steps { buildAndPushStage() } }
def call(Map config = [:]) {
    def servicesFile = config.servicesFile ?: (env.SERVICES_FILE?.trim() ?: 'services.yml')
    def servicesConfig = readYaml file: servicesFile
    servicesConfig.services.each { svc ->
        def key = svc.name?.trim()?.toUpperCase()
        def imageName = svc.image_name ?: svc.name
        if (env."DO_${key}" == '1') {
            buildAndPushService([
                serviceName     : imageName,
                version         : env.VERSION,
                servicePath     : svc.path,
                dockerfile      : svc.dockerfile ?: 'Dockerfile',
                target          : svc.target,
                nexusUrl        : env.NEXUS_URL,
                nexusRegistryUrl: env.NEXUS_REGISTRY_URL,
                registryPath    : env.REGISTRY_PATH,
                jenkinsRegistry : env.HARBOR_REGISTRY,
                envFile         : svc.env_file,
                pushLatest      : svc.push_latest,
                buildArgs       : svc.build_args ?: [:]
            ])
        } else {
            echo "⏭️ [${svc.name}]: değişiklik yok — build & push atlanıyor."
        }
    }
}
