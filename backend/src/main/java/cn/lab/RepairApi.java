package cn.lab;

import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.*;
import static cn.lab.Rules.*;
import java.util.*;

@RestController
@RequestMapping("/api")
@Transactional(isolation=Isolation.READ_COMMITTED)
class RepairApi {
    private final JdbcTemplate db;
    RepairApi(JdbcTemplate db){this.db=db;}
    record Report(long deviceId,String description){}
    record Work(long deviceId,String note,List<Long> reports){}
    record Result(String result){}

    @PostMapping("/student/reports")
    void submit(@AuthenticationPrincipal AppUser user,@RequestBody Report r){
        db.queryForMap("SELECT device_id FROM device WHERE device_id=? FOR UPDATE",r.deviceId);
        db.update("INSERT INTO fault_report(device_id,user_id,description) VALUES (?,?,?)",r.deviceId,user.userId,required(r.description,300));
    }

    @PostMapping("/admin/reports/{id}")
    void resolve(@PathVariable long id,@RequestBody Result result){
        require(db.queryForObject("SELECT COUNT(*) FROM fault_maintenance JOIN maintenance USING(maint_id) WHERE report_id=? AND finished_at IS NULL",Integer.class,id)==0,"请先完成关联维修");
        require(db.update("UPDATE fault_report SET status='已处理',result=? WHERE report_id=? AND status<>'已处理'",
            required(result.result,300),id)==1,"报修已结单或不存在");
    }

    @PostMapping("/admin/maintenance")
    void start(@RequestBody Work work){
        String status=db.queryForObject("SELECT device_status FROM device WHERE device_id=? FOR UPDATE",String.class,work.deviceId);
        require(!"维修中".equals(status),"已有未完成的维修保养");
        require(db.queryForObject("""
            SELECT COUNT(*) FROM reservation JOIN device_slot USING(slot_id)
            WHERE device_id=? AND booking_status='使用中'""",Integer.class,work.deviceId)==0,"设备使用中，请先签退");
        db.update("INSERT INTO maintenance(device_id,maint_note) VALUES (?,?)",work.deviceId,required(work.note,300));
        long id=db.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
        if(work.reports!=null) for(Long report:new TreeSet<>(work.reports)){
            require(db.update("UPDATE fault_report SET status='处理中' WHERE report_id=? AND device_id=? AND status<>'已处理'",
                report,work.deviceId)==1,"只能关联同一设备未结单的报修");
            db.update("INSERT INTO fault_maintenance(report_id,maint_id,device_id) VALUES (?,?,?)",report,id,work.deviceId);
        }
        db.update("UPDATE device SET device_status='维修中' WHERE device_id=?",work.deviceId);
    }

    @PostMapping("/admin/maintenance/{id}/finish")
    void finish(@PathVariable long id,@RequestBody Result result){
        long deviceId=db.queryForObject("SELECT device_id FROM maintenance WHERE maint_id=?",Long.class,id);
        db.queryForMap("SELECT device_id FROM device WHERE device_id=? FOR UPDATE",deviceId);
        require(db.update("UPDATE maintenance SET finished_at=NOW() WHERE maint_id=? AND finished_at IS NULL",id)==1,"已完工");
        db.update("UPDATE device SET device_status='可预约' WHERE device_id=?",deviceId);
        String note=optional(result.result,300);
        if(note!=null) db.update("""
            UPDATE fault_report f JOIN fault_maintenance fm USING(report_id)
            SET f.status='已处理',f.result=? WHERE fm.maint_id=? AND f.status='处理中'""",note,id);
    }
}
