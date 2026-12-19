pipeline {
    agent any
    options { skipDefaultCheckout(); timestamps(); disableConcurrentBuilds() }
    parameters {
        choice(name: 'JDK_MODE', choices: ['parallel', 'sequential'], description: 'Comparer la durée')
        choice(name: 'TP5_CACHE_MODE', choices: ['offline', 'warmup'], description: 'Cache déjà préparé au TP5')
        string(name: 'SMOKE_PORT', defaultValue: '18080', description: 'Port local de recette')
        string(name: 'MAVEN_JDK17', defaultValue: 'maven:3.9.9-eclipse-temurin-17', description: 'Image autorisée labo')
        string(name: 'MAVEN_JDK21', defaultValue: 'maven:3.9.9-eclipse-temurin-21', description: 'Image autorisée labo')
        string(name: 'SONAR_SERVER', defaultValue: 'SonarQube', description: 'Nom déclaré dans Jenkins')
        string(name: 'SONAR_SCANNER_VERSION', defaultValue: '5.0.0.4389', description: 'Adapter à la version validée au labo')
        string(name: 'SONAR_PROJECT_KEY', defaultValue: 'code212-reservations', description: 'Projet SonarQube')
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
                sh '''
                    git rev-parse HEAD | tee revision.txt
                    git rev-list --parents -n 1 HEAD | tee revision-parents.txt
                    printf "TP6_BRANCH=%s\n" "$BRANCH_NAME"
                    printf "TP6_CHANGE_ID=%s\n" "${CHANGE_ID:-}"
                    printf "TP6_REVISION=%s\n" "$(cat revision.txt)"
                '''
                stash name: 'sources', includes: '**/*', excludes: 'target/**,.git/**,promotion/**,reservations-1.0.0.jar,artifact.sha256'
            }
        }
        stage('Vérification Maven') {
            steps {
                sh 'mvn -B clean verify'
                recordCoverage tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']]
            }
            post { always { junit 'target/surefire-reports/TEST-*.xml' } }
        }
        stage('Analyse SonarQube') {
            when { branch 'main' }
            steps {
                withSonarQubeEnv(params.SONAR_SERVER ?: 'SonarQube') {
                    sh 'test -f target/site/jacoco/jacoco.xml && env -u BRANCH_NAME -u CHANGE_ID -u CHANGE_BRANCH -u CHANGE_TARGET mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:5.0.0.4389:sonar -Dsonar.projectKey=code212-reservations -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml'
                }
            }
        }
        stage('Quality Gate') {
            when { branch 'main' }
            steps { timeout(time: 10, unit: 'MINUTES') { waitForQualityGate abortPipeline: true } }
        }
        stage('Matrice JDK') {
            agent { label 'code212-tp5-docker' }
            steps {
                script {
                    def jobs = [
                        'JDK 17': { matrixBuild('17', params.MAVEN_JDK17 ?: 'maven:3.9.9-eclipse-temurin-17') },
                        'JDK 21': { matrixBuild('21', params.MAVEN_JDK21 ?: 'maven:3.9.9-eclipse-temurin-21') }
                    ]
                    def started = System.currentTimeMillis()
                    if ((params.JDK_MODE ?: 'parallel') == 'parallel') { parallel jobs }
                    else { jobs.each { name, run -> run() } }
                    echo "Matrice ${params.JDK_MODE}: ${System.currentTimeMillis()-started} ms"
                }
            }
            post { always { archiveArtifacts artifacts: 'matrix-jdk-*/versions.txt,matrix-jdk-*/revision.txt,matrix-jdk-*/target/surefire-reports/TEST-*.xml', allowEmptyArchive: true } }
        }
        stage('Artifact valide') {
            steps {
                sh 'cp target/reservations-1.0.0.jar .; sha256sum reservations-1.0.0.jar | tee artifact.sha256'
                archiveArtifacts artifacts: 'reservations-1.0.0.jar,artifact.sha256,revision.txt,revision-parents.txt', fingerprint: true
                stash name: 'validated-jar', includes: 'reservations-1.0.0.jar,artifact.sha256,scripts/smoke-jar.sh'
                echo 'TP6_ARTIFACT_ARCHIVED'
            }
        }
        stage('Approbation main') {
            when { beforeInput true; branch 'main' }
            options { timeout(time: 10, unit: 'MINUTES') }
            input {
                message 'TP6 : Promouvoir le JAR valide ?'
                id 'tp6-promotion'
                ok 'Approuver'
            }
            steps { echo 'TP6_APPROVED' }
        }
        stage('Recette du JAR') {
            when { branch 'main' }
            steps {
                dir('promotion') {
                    deleteDir()
                    unstash 'validated-jar'
                    sh 'bash scripts/smoke-jar.sh "${SMOKE_PORT:-18080}"'
                }
            }
            post {
                always {
                    archiveArtifacts artifacts: 'promotion/smoke.log,promotion/health.txt,promotion/http-status.txt,promotion/promoted.sha256', allowEmptyArchive: true
                }
            }
        }
    }
}

def matrixBuild(String jdk, String image) {
    stage("Tests JDK ${jdk}") {
        dir("matrix-jdk-${jdk}") {
            deleteDir()
            unstash 'sources'
            try {
                docker.image(image).inside("-v code212-tp5-maven-cache-${jdk}:/tp5-m2") {
                    sh '''
                        set -eu
                        { cat revision.txt; java -version; mvn -version; } > versions.txt 2>&1
                        cat versions.txt
                        if [ "${TP5_CACHE_MODE:-offline}" = offline ]; then
                            mvn -o -B -Dmaven.repo.local=/tp5-m2 clean verify
                        else
                            mvn -B -Dmaven.repo.local=/tp5-m2 clean verify
                        fi
                    '''
                }
            } finally {
                junit testResults: 'target/surefire-reports/TEST-*.xml', allowEmptyResults: false
            }
        }
    }
}
