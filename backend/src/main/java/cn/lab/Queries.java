package cn.lab;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
class Queries {
    private final JdbcTemplate db;
    Queries(JdbcTemplate db){this.db=db;}

    @GetMapping("/dashboard")
    @Transactional(readOnly=true)
    Map<String,Object> dashboard(@AuthenticationPrincipal AppUser me){
        Map<String,Object> data=new HashMap<>();
        data.put("me",me);
        data.put("today",LocalDate.now());
        data.put("labs",db.queryForList("""
            SELECT l.*,u.full_name AS manager_name FROM lab_room l
            JOIN app_user u ON u.user_id=l.manager_id ORDER BY lab_id"""));
        data.put("categories",db.queryForList("SELECT * FROM device_category ORDER BY category_id"));
        data.put("devices",db.queryForList("""
            SELECT d.*,l.lab_name,l.location,c.category_name FROM device d
            JOIN lab_room l USING(lab_id) JOIN device_category c USING(category_id) ORDER BY device_id"""));
        long owner=me.admin()?0:me.userId;
        data.put("bookings",db.queryForList("""
            SELECT b.*,u.full_name,u.user_no,d.device_name,d.device_id,d.device_status,l.lab_name,
                s.start_at,s.end_at,s.end_at<=NOW() AS expired,s.start_at<=NOW() AND NOW()<s.end_at AS current_slot,
                r.decision,r.review_note,r.reviewed_at,a.full_name AS reviewer,
                g.check_in_at,g.check_out_at,g.condition_note,g.usage_note
            FROM reservation b JOIN app_user u ON u.user_id=b.user_id
            JOIN device_slot s ON s.slot_id=b.slot_id JOIN device d ON d.device_id=s.device_id
            JOIN lab_room l ON l.lab_id=d.lab_id
            LEFT JOIN booking_review r ON r.booking_id=b.booking_id LEFT JOIN app_user a ON a.user_id=r.reviewer_id
            LEFT JOIN usage_record g ON g.booking_id=b.booking_id
            WHERE (?=0 OR b.user_id=?) ORDER BY b.booking_id DESC""",owner,owner));
        data.put("reports",db.queryForList("""
            SELECT f.*,d.device_name,u.full_name,u.user_no FROM fault_report f
            JOIN device d USING(device_id) JOIN app_user u USING(user_id)
            WHERE (?=0 OR f.user_id=?) ORDER BY report_id DESC""",owner,owner));
        if(me.admin()){
            data.put("users",db.queryForList("SELECT user_id,user_no,full_name,user_role,gender,enabled_flag FROM app_user ORDER BY user_role='管理员',user_id"));
            data.put("maintenance",db.queryForList("""
                SELECT m.*,d.device_name,(SELECT GROUP_CONCAT(f.report_id) FROM fault_maintenance f
                WHERE f.maint_id=m.maint_id) AS reports FROM maintenance m JOIN device d USING(device_id)
                ORDER BY maint_id DESC"""));
        }
        return data;
    }

    @GetMapping("/devices/{id}/slots")
    List<Map<String,Object>> slots(@PathVariable long id,@RequestParam LocalDate date){
        return db.queryForList("""
            SELECT s.*,b.booking_id IS NOT NULL AS taken,s.end_at<=NOW() AS expired
            FROM device_slot s LEFT JOIN reservation b ON b.occupied_slot=s.slot_id
            WHERE s.device_id=? AND start_at>=? AND start_at<? ORDER BY start_at""",id,date,date.plusDays(1));
    }
}
