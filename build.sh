./mvnw clean package -DskipTests
mkdir -p target/deploy-config/WEB-INF/classes
install -m 600 .env target/deploy-config/WEB-INF/classes/.env
jar uf target/workshop-management.war -C target/deploy-config WEB-INF/classes/.env
jar tf target/workshop-management.war | grep 'WEB-INF/classes/.env'