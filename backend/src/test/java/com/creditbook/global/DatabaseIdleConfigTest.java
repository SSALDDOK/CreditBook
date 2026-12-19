package com.creditbook.global;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.health.autoconfigure.contributor.HealthContributorAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.health.DataSourceHealthContributorAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.zaxxer.hikari.HikariDataSource;

/**
 * 아무도 쓰지 않을 때 DB 를 깨우지 않는 설정. 운영 DB(Neon)는 5분 동안 조용해야 잠들고, 켜져 있던 시간만큼 월 무료 한도를 쓴다.
 * application.yml 만 읽어 확인한다 — DB 에는 접속하지 않는다.
 */
class DatabaseIdleConfigTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withInitializer(new ConfigDataApplicationContextInitializer())
			.withConfiguration(AutoConfigurations.of(DataSourceAutoConfiguration.class,
					HealthContributorAutoConfiguration.class, DataSourceHealthContributorAutoConfiguration.class))
			.withPropertyValues("spring.datasource.url=jdbc:postgresql://localhost:1/none");

	@Test
	@DisplayName("쓰지 않는 DB 연결은 모두 닫고, 연결 유지 확인을 보내지 않는다")
	void idle_connections_are_closed_without_keepalive() {
		runner.run(context -> {
			HikariDataSource dataSource = context.getBean(HikariDataSource.class);

			assertThat(dataSource.getMinimumIdle()).isZero();
			assertThat(dataSource.getKeepaliveTime()).isZero();
			assertThat(dataSource.getIdleTimeout()).isEqualTo(60_000);
		});
	}

	@Test
	@DisplayName("헬스 체크는 DB 를 조회하지 않는다")
	void health_check_does_not_query_database() {
		runner.run(context -> assertThat(context).hasNotFailed().doesNotHaveBean("dbHealthContributor"));
	}

}
