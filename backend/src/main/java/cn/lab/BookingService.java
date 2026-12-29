package cn.lab;

import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.*;
import java.util.*;
import static cn.lab.Rules.*;

@Service
@Transactional(isolation=Isolation.READ_COMMITTED)
class BookingService {
    private final JdbcTemplate db;
    BookingService(JdbcTemplate db){this.db=db;}

    private void lockDevice(long id,boolean mustOpen){
        String status=db.queryForObject("SELECT device_status FROM device WHERE device_id=? FOR UPDATE",String.class,id);
        require(!mustOpen || "可预约".equals(status),"设备当前不可预约或使用");
    }

    void addSlot(long deviceId,LocalDateTime start,LocalDateTime end){
        require(start!=null && end!=null && end.isAfter(start) && end.isAfter(LocalDateTime.now())
            && start.toLocalDate().equals(end.toLocalDate()),"请选择同一天内尚未结束的有效时段");
        lockDevice(deviceId,false);
        require(db.queryForObject("SELECT COUNT(*) FROM device_slot WHERE device_id=? AND start_at<? AND end_at>?",
            Integer.class,deviceId,end,start)==0,"与已有时段重叠");
        db.update("INSERT INTO device_slot(device_id,start_at,end_at) VALUES (?,?,?)",deviceId,start,end);
    }

    void toggle(long slotId,boolean open){
        db.queryForMap("SELECT * FROM device_slot WHERE slot_id=? FOR UPDATE",slotId);
        require(db.queryForObject("SELECT COUNT(*) FROM reservation WHERE occupied_slot=?",Integer.class,slotId)==0,"时段已被预约");
        db.update("UPDATE device_slot SET open_flag=? WHERE slot_id=?",open,slotId);
    }

    void apply(long userId,long slotId,String purpose){
        long deviceId=db.queryForObject("SELECT device_id FROM device_slot WHERE slot_id=?",Long.class,slotId);
        lockDevice(deviceId,true);
        db.queryForMap("SELECT user_id FROM app_user WHERE user_id=? FOR UPDATE",userId);
        var slot=db.queryForMap("SELECT *,IF(end_at>NOW(),1,0) valid_time FROM device_slot WHERE slot_id=? FOR UPDATE",slotId);
        require(number(slot,"open_flag")==1 && number(slot,"valid_time")==1,"时段已关闭或已结束");
        require(db.queryForObject("""
            SELECT COUNT(*) FROM reservation b JOIN device_slot s USING(slot_id)
            WHERE b.occupied_slot IS NOT NULL AND (b.slot_id=? OR
            (b.user_id=? AND s.start_at<? AND s.end_at>?))""",Integer.class,slotId,userId,slot.get("end_at"),slot.get("start_at"))==0,
            "该时段已占用或与本人其他预约冲突");
        db.update("INSERT INTO reservation(user_id,slot_id,purpose) VALUES (?,?,?)",userId,slotId,required(purpose,200));
    }

    record Action(String action,String note,String condition){}
    void change(AppUser user,long id,Action a){
        long deviceId=db.queryForObject("SELECT device_id FROM reservation JOIN device_slot USING(slot_id) WHERE booking_id=?",Long.class,id);
        String action=required(a.action,20);
        lockDevice(deviceId,List.of("approve","in").contains(action));
        if(List.of("approve","in").contains(action))
            require(db.queryForObject("SELECT COUNT(*) FROM fault_report WHERE device_id=? AND status<>'已处理'",Integer.class,deviceId)==0,
                "设备有待核实或未结单的报修，暂不能通过审批或签到");
        var row=db.queryForMap("""
            SELECT b.*,IF(s.start_at<=NOW(),1,0) started,IF(s.end_at>NOW(),1,0) valid_time
            FROM reservation b JOIN device_slot s USING(slot_id) WHERE booking_id=? FOR UPDATE""",id);
        String status=(String) row.get("booking_status");
        boolean review=List.of("approve","reject").contains(action);
        if(user.admin()!=review || (!review && user.userId!=number(row,"user_id")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"无权处理该申请");
        boolean valid=number(row,"valid_time")==1;
        String target;
        switch(action){
            case "approve","reject" -> {
                require("待审批".equals(status) && valid,"申请已过期或已处理");
                target=action.equals("approve")?"已通过":"已驳回";
                db.update("INSERT INTO booking_review(booking_id,reviewer_id,decision,review_note) VALUES (?,?,?,?)",
                    id,user.userId,target,optional(a.note,200));
            }
            case "cancel" -> {
                require(valid && List.of("待审批","已通过").contains(status),"该申请不能取消");
                target="已取消";
            }
            case "in" -> {
                require("已通过".equals(status) && valid && number(row,"started")==1,"请在已批准的时段内签到");
                require(db.queryForObject("""
                    SELECT COUNT(*) FROM reservation JOIN device_slot USING(slot_id)
                    WHERE device_id=? AND booking_status='使用中'""",Integer.class,deviceId)==0,"上一位使用者尚未签退");
                db.update("INSERT INTO usage_record(booking_id,user_id) VALUES (?,?)",id,user.userId);
                target="使用中";
            }
            case "out" -> {
                require("使用中".equals(status),"请先签到");
                db.update("UPDATE usage_record SET check_out_at=NOW(),condition_note=?,usage_note=? WHERE booking_id=?",
                    required(a.condition,200),optional(a.note,200),id);
                target="已完成";
            }
            default -> throw new IllegalArgumentException();
        }
        db.update("UPDATE reservation SET booking_status=?,cancel_reason=? WHERE booking_id=?",target,
            action.equals("cancel")?required(a.note,200):null,id);
    }
}
