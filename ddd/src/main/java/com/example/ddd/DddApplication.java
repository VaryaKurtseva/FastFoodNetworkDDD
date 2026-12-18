package com.example.ddd;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DddApplication {

	private static final Logger log = LoggerFactory.getLogger(DddApplication.class);

	@Value("${server.port:8088}")
	private String serverPort;

	@Value("${spring.datasource.url:не задан}")
	private String postgresUrl;

	@Value("${clickhouse.url:не задан}")
	private String clickHouseUrl;

	public static void main(String[] args) {
		SpringApplication.run(DddApplication.class, args);
	}

	/**
	 * Печатает в лог адреса после полного старта приложения —
	 * удобно, чтобы не искать порт в логах Spring.
	 */
	@EventListener(ApplicationReadyEvent.class)
	public void printStartupInfo() {
		String base = "http://localhost:" + serverPort;
		log.info("""

                ============================================================
                  FastFood Network — приложение запущено
                ============================================================
                  Главная:            {}
                  Заказы:             {}/orders
                  Склад:              {}/inventory
                  Закупки:            {}/purchasing
                  Отчёт (ClickHouse): {}/reports/completed
                ------------------------------------------------------------
                  PostgreSQL:  {}
                  ClickHouse:  {}
                ============================================================
                """, base, base, base, base, base, postgresUrl, clickHouseUrl);
	}
}