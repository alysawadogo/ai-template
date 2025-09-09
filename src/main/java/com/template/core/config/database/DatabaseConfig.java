package com.template.core.config.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.Arrays;

@Slf4j
@Configuration
public class DatabaseConfig {

    @Value("${spring.datasource.url}")
    private String dbUrl;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;
    
    @Value("${spring.datasource.hikari.maximum-pool-size:50}")
    private int maximumPoolSize;
    
    @Value("${spring.datasource.hikari.minimum-idle:10}")
    private int minimumIdle;
    
    private final Environment environment;
    private final MeterRegistry meterRegistry;
    
    public DatabaseConfig(Environment environment, MeterRegistry meterRegistry) {
        this.environment = environment;
        this.meterRegistry = meterRegistry;
    }

    @Bean
    public DataSource dataSource() {
        log.info("Configuring database connection with URL: {}", dbUrl);
        log.info("Active profiles: {}", Arrays.toString(environment.getActiveProfiles()));
        
        boolean isLocalProfile = Arrays.asList(environment.getActiveProfiles()).contains("local");
        
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(dbUrl);
        config.setUsername(dbUsername);
        config.setPassword(dbPassword);
        config.setMaximumPoolSize(maximumPoolSize);
        config.setMinimumIdle(minimumIdle);
        config.setIdleTimeout(300000); // 5 minutes
        config.setConnectionTimeout(20000); // 20 seconds
        config.setValidationTimeout(5000); // 5 seconds
        config.setMaxLifetime(1800000); // 30 minutes
        config.setKeepaliveTime(60000); // 1 minute
        config.setPoolName("TemplateHikariPool");
        
        // Enable leak detection
        config.setLeakDetectionThreshold(60000); // 1 minute
        
        // Add additional connection properties for PostgreSQL
        config.addDataSourceProperty("application_name", "template-backend");
        config.addDataSourceProperty("reWriteBatchedInserts", "true");
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        
        // Configure SSL based on environment
        if (isLocalProfile) {
            log.info("Local profile detected - setting SSL mode to 'disable'");
            // SSL is already disabled by the URL parameter in local config
        } else {
            log.info("Production profile detected - setting SSL mode to 'require'");
            config.addDataSourceProperty("sslmode", "require");
            // Supabase specific SSL configuration
            config.addDataSourceProperty("sslcert", "");
            config.addDataSourceProperty("sslkey", "");
            config.addDataSourceProperty("sslrootcert", "");
        }
        
        HikariDataSource dataSource = new HikariDataSource(config);
        
        // Register connection pool metrics with tags
        Tags tags = Tags.of(
            Tag.of("pool", config.getPoolName()),
            Tag.of("context", "main")
        );
        
        // Register metrics using the pool
        meterRegistry.gauge("hikari.connections.active",
            tags,
            dataSource.getHikariPoolMXBean(),
            pool -> pool != null ? pool.getActiveConnections() : 0);
            
        meterRegistry.gauge("hikari.connections.idle",
            tags,
            dataSource.getHikariPoolMXBean(),
            pool -> pool != null ? pool.getIdleConnections() : 0);
            
        meterRegistry.gauge("hikari.connections.total",
            tags,
            dataSource.getHikariPoolMXBean(),
            pool -> pool != null ? pool.getTotalConnections() : 0);
        
        return dataSource;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        JdbcTemplate template = new JdbcTemplate(dataSource);
        template.setFetchSize(1000); // Optimize for batch operations
        return template;
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}