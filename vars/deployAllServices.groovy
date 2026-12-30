// services.yml'deki tüm servisleri hedef IP'lere deploy eder: önce imajları önden çeker,
// sonra (yalnızca değişen) servisleri deploy eder. `docker compose up`ın her host'ta tam olarak
// bir kez çalışmasını, o host'a deploy eden SON servis üzerinden garanti eder.
//
// Kullanım (Jenkinsfile):
//   deployAllServices([
//       appName        : env.APP,
//       version        : env.VERSION,
//       nexusUrl       : CFG.NEXUS_URL,
//       registryPath   : CFG.REGISTRY_PATH,
//       credentialsMap : collectCredentials()
//   ])
def call(Map config) {
    def servicesFile = config.servicesFile ?: (env.SERVICES_FILE?.trim() ?: 'services.yml')
    def appName = config.appName
    def version = config.version
    def nexusUrl = config.nexusUrl
    def nexusRegistryUrl = config.nexusRegistryUrl ?: env.NEXUS_REGISTRY_URL ?: nexusUrl
    def registryPath = config.registryPath
    def nexusCredentialId = config.nexusCredentialId ?: env.NEXUS_CREDENTIAL_ID ?: 'Nexus_Credentials'
    def credentialsMap = config.credentialsMap ?: [:]
    // İkisi de null geçilir ki varsayılanı deployService belirlesin: Groovy'de `?: false` null ile
    // false'ı ayırmadığı için parametre verilmese de açıkça false gidiyor, deployService'in
    // varsayılanına (true) hiç ulaşılmıyordu.
    def pruneImages = config.pruneImages     // opsiyonel: null → deployService varsayılanı (true)
    def forceRecreate = config.forceRecreate // opsiyonel: null → deployService varsayılanı (true)

    def servicesConfig = readYaml file: servicesFile

    def normalizeKey = { name -> name?.trim()?.toUpperCase() }
    def resolveImageName = { name, imageName -> imageName ?: name }
    // Öncelik: pipeline parametresi DEPLOY_TARGETS → services.yml servis bazlı deploy_targets →
    // Initialize stage'inde environments.<ortam>.deploy_targets'tan set edilen GLOBAL_TARGETS → IP1..IP4
    def resolveTargets = { svc ->
        if (env.DEPLOY_TARGETS?.trim()) {
            env.DEPLOY_TARGETS.split(',').collect { it.trim() }.findAll { it }
        } else if (svc?.deploy_targets) {
            svc.deploy_targets.collect { it.toString().trim() }.findAll { it }
        } else if (env.GLOBAL_TARGETS?.trim()) {
            env.GLOBAL_TARGETS.split(',').collect { it.trim() }.findAll { it }
        } else {
            [env.IP1, env.IP2, env.IP3, env.IP4].findAll { it?.trim() }
        }
    }
    def isDeployingSvc = { svc ->
        (env."DO_${normalizeKey(svc.name)}" ?: '0') == '1' || env.PULL_EXISTING == '1'
    }
    // Jenkinsfile'daki environment{} bloğundan (ortam bazlı) geliyorsa öncelik onda; yoksa
    // services.yml'deki servis alanı, o da yoksa varsayılan kullanılır (DEPLOY_TARGETS ile aynı mantık).
    def resolveComposeFile = { svc ->
        env.DOCKER_COMPOSE_FILE?.trim() ?: (svc.docker_compose_file ?: 'docker-compose.yml')
    }
    def resolveComposeRemoteFile = { svc ->
        env.DOCKER_COMPOSE_REMOTE_FILE?.trim() ?: (svc.docker_compose_remote_file ?: resolveComposeFile(svc))
    }
    // Öncelik: services.yml servis alanı → Initialize stage'inin environments.<ortam>'dan
    // yazdığı GLOBAL_* → çağrıdaki config → varsayılan.
    // globalConfig'e BİLEREK bakılmıyor: orası tüm projelerin paylaştığı tek dosya,
    // SSH kullanıcısı/portu ise proje ve ortam bazında değişiyor.
    def resolveSshUser = { svc ->
        svc.ssh_user ?: env.GLOBAL_SSH_USER?.trim() ?: config.sshUser ?: 'your-user'
    }
    def resolveSshPort = { svc ->
        svc.ssh_port ?: (env.GLOBAL_SSH_PORT?.trim() ? env.GLOBAL_SSH_PORT.toInteger() : null) ?: config.sshPort ?: 22
    }

    // Yalnizca deploy EDİLECEK servisler onden çekilir. Önceki sürüm tüm servisleri çekiyordu:
    //  - değişmemiş servisin imajı boşuna indiriliyordu (üstelik pullService once `docker rmi` ile
    //    doğru duran yerel kopyayı siliyor, yani her seferinde baştan çekiyordu),
    //  - pullService hata durumunda `error` attığı için, o VERSION için hiç push edilmemiş bir
    //    servis tüm deploy'u düşürüyordu.
    echo "📥 Deploy edilecek servis imajları önceden Nexus'tan çekiliyor..."
    servicesConfig.services.each { svc ->
        if (!isDeployingSvc(svc)) {
            echo "⏭️ [${svc.name}]: değişmedi → ön çekim atlanıyor."
            return
        }
        def imageName = resolveImageName(svc.name, svc.image_name)
        resolveTargets(svc).each { ip ->
            pullService([
                serviceName      : svc.name,
                imageName        : imageName,
                version          : version,
                deployIp         : ip,
                nexusUrl         : nexusUrl,
                nexusRegistryUrl : nexusRegistryUrl,
                registryPath     : registryPath,
                nexusCredentialId: nexusCredentialId,
                sshUser          : resolveSshUser(svc),
                sshPort          : resolveSshPort(svc)
            ])
        }
    }

    // Her IP için o IP'ye deploy olan SON servisi bul; compose up her host'ta tam olarak bir kez
    // çalışsın. (Servisler farklı deploy_targets kullanabildiği için tek bir global "son servis"
    // yeterli değil.)
    // Anahtar ip + compose dosyası: aynı host'ta farklı compose dosyası kullanan servisler varken
    // yalnızca IP'ye göre "son servis" seçilince diğerinin compose'u hiç up edilmiyordu.
    def composeKey = { svc, ip -> "${ip}:${resolveComposeRemoteFile(svc)}".toString() }
    def lastDeployingSvcByIp = [:]
    servicesConfig.services.each { svc ->
        if (!isDeployingSvc(svc)) return
        resolveTargets(svc).each { ip -> lastDeployingSvcByIp[composeKey(svc, ip)] = svc }
    }

    servicesConfig.services.each { svc ->
        def imageName = resolveImageName(svc.name, svc.image_name)
        def shouldDeploy = isDeployingSvc(svc)
        resolveTargets(svc).each { ip ->
            if (!shouldDeploy) {
                echo "⏭️ [${svc.name} @ ${ip}]: değişmedi → deploy atlanıyor."
                return
            }
            // credentialsMap her deploy edilen servise geçilir (sadece "ilk" servise değil) —
            // aksi halde ilk servis dışındaki bir servis değiştiğinde .env credential güncellemesi
            // hiç uygulanmaz (hepsi aynı appName'in paylaştığı .env'e yazar).
            deployService([
                serviceName            : imageName,
                imageName              : imageName,
                version                : version,
                appName                : appName,
                deployIp               : ip,
                nexusUrl               : nexusUrl,
                nexusRegistryUrl       : nexusRegistryUrl,
                registryPath           : registryPath,
                dockerComposeFile      : resolveComposeFile(svc),
                dockerComposeRemoteFile: resolveComposeRemoteFile(svc),
                envFile                : svc.env_file,
                extraEnvVars           : credentialsMap,
                extraFiles             : svc.extra_files ?: [],
                shouldPull             : false,
                sshUser                : resolveSshUser(svc),
                sshPort                : resolveSshPort(svc),
                runCompose             : (lastDeployingSvcByIp[composeKey(svc, ip)] == svc),
                pruneImages            : pruneImages,
                forceRecreate          : forceRecreate,
                composeWait            : (config.composeWait != null) ? config.composeWait : true,
                composeWaitTimeout     : config.composeWaitTimeout, // null → deployService varsayılanı (420)
                pruneDangling          : (config.pruneDangling != null) ? config.pruneDangling : true
            ])
        }
    }
}
