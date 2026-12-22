package com.pet.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 本地演示专用。唯一键冲突时保留管理员设置的容量、停诊状态和已约人数。 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "pet.demo-schedules.enabled", havingValue = "true")
public class DemoSchedules {
    private final JdbcTemplate db;

    public DemoSchedules(JdbcTemplate db) {
        this.db = db;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 0 * * *", zone = "Asia/Shanghai")
    public void fillWeek() {
        db.update("""
                INSERT INTO doctor_schedule (doctor_id,work_date,period,capacity,booked,status)
                SELECT d.id,DATE_ADD(CURDATE(), INTERVAL days.n DAY),slots.part,6,0,1
                FROM doctor d JOIN sys_user u ON u.id=d.user_id
                CROSS JOIN (SELECT 0 n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3
                            UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6) days
                CROSS JOIN (SELECT 'AM' part UNION ALL SELECT 'PM') slots
                WHERE d.status=1 AND u.status=1 AND u.role='DOCTOR'
                  AND u.username REGEXP '^doctor[1-7]$' AND u.email=CONCAT(u.username,'@petclinic.com')
                ON DUPLICATE KEY UPDATE booked=doctor_schedule.booked
                """);
    }
}
