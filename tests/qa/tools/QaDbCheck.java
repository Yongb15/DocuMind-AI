package com.documind.qa;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * QA 전용 읽기 도구 (D-89, D-90). 앱 소스가 아니며 저장소의 backend/에 넣지 않는다.
 * QA가 scratchpad의 작업 트리 사본에만 복사해 빌드한다.
 *
 * 사용: java -jar documind.jar --spring.profiles.active=qa-db --spring.main.web-application-type=none
 *        --qa.sql="SHOW CREATE TABLE chunk || SELECT COUNT(*) FROM document"
 * 작업 디렉터리를 backend/로 두면 Spring이 application-local.yml을 스스로 읽는다.
 * QA는 그 파일을 열거나 출력·복사하지 않는다. 이 도구도 접속 정보를 출력하지 않는다.
 * SELECT·SHOW 외 문장은 실행하지 않고 거부한다.
 */
@Component
@Profile("qa-db")
public class QaDbCheck implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;
    private final ApplicationContext context;

    public QaDbCheck(JdbcTemplate jdbcTemplate, ApplicationContext context) {
        this.jdbcTemplate = jdbcTemplate;
        this.context = context;
    }

    @Override
    public void run(String... args) {
        // 쉼표가 들어간 SQL이 배열로 쪼개지지 않도록 원문 문자열을 받아 "||"로만 나눈다
        String raw = context.getEnvironment().getProperty("qa.sql", "");
        String[] sqls = raw.isBlank() ? new String[0] : raw.split("\\|\\|");
        for (String sql : sqls) {
            String trimmed = sql.trim();
            String head = trimmed.toUpperCase(Locale.ROOT);
            if (!(head.startsWith("SELECT ") || head.startsWith("SHOW ")) || trimmed.contains(";")) {
                System.out.println("QA-DB REJECTED (SELECT/SHOW 한 문장만 허용): " + trimmed);
                continue;
            }
            System.out.println("QA-DB >>> " + trimmed);
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(trimmed);
            for (Map<String, Object> row : rows) {
                System.out.println("QA-DB " + row);
            }
            System.out.println("QA-DB <<< rows=" + rows.size());
        }
        System.exit(SpringApplication.exit(context, () -> 0));
    }
}
