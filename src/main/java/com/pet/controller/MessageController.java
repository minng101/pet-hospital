package com.pet.controller;

import com.pet.common.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/user/messages")
public class MessageController {
    private final JdbcTemplate db;

    public MessageController(JdbcTemplate db) {
        this.db = db;
    }

    public record Item(long id, String body, String link, boolean seen, String time) {}
    public record Inbox(long user, int unread, List<Item> items) {}

    @GetMapping
    public Inbox inbox(HttpSession session) {
        long user = SessionUtil.get(session).getId();
        var items = db.query("""
                SELECT * FROM clinic_message WHERE recipient=? ORDER BY id DESC LIMIT 30
                """, (rs, i) -> new Item(rs.getLong("id"), rs.getString("body"), rs.getString("link"),
                rs.getBoolean("seen"), rs.getString("created_at").substring(0,16)), user);
        int unread = db.queryForObject("SELECT COUNT(*) FROM clinic_message WHERE recipient=? AND seen=0",
                Integer.class, user);
        return new Inbox(user, unread, items);
    }

    @PostMapping("/read")
    public int read(HttpSession session, @RequestParam long id,
                    @RequestParam(defaultValue="false") boolean all) {
        String condition = all ? "id<=?" : "id=?";
        return db.update("UPDATE clinic_message SET seen=1 WHERE recipient=? AND seen=0 AND " + condition,
                SessionUtil.get(session).getId(), id);
    }
}
