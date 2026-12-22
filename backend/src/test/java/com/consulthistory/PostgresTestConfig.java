package com.consulthistory;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import java.nio.file.Path;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfig {

    private static final Path POSTGRES_DIR = Path.of("../docker/postgres");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        String image = new ImageFromDockerfile("consult-history-db-test", false)
                .withFileFromPath(".", POSTGRES_DIR)
                .get();
        return new PostgreSQLContainer(DockerImageName.parse(image).asCompatibleSubstituteFor("postgres"))
                .withCopyFileToContainer(MountableFile.forHostPath(POSTGRES_DIR.resolve("init.sql")),
                        "/docker-entrypoint-initdb.d/init.sql");
    }
}
