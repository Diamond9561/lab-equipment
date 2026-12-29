package cn.lab;

import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import static cn.lab.Rules.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
@Transactional
class AdminApi {
    private final JdbcTemplate db;
    AdminApi(JdbcTemplate db){this.db=db;}

    record Account(Long user_id,String user_no,String full_name,String gender,String user_role,int enabled_flag,String password){}
    @PostMapping("/users")
    void saveAccount(@AuthenticationPrincipal AppUser me,@RequestBody Account a){
        String name=required(a.full_name,40),no=required(a.user_no,24);
        require("管理员".equals(a.user_role)||"学生".equals(a.user_role),"请选择角色");
        if(a.user_id==null){
            db.update("INSERT INTO app_user(full_name,user_no,gender,user_role,enabled_flag,password_hash) VALUES (?,?,?,?,?,?)",
                name,no,a.gender,a.user_role,a.enabled_flag,password(a.password));
        }else{
            var old=db.queryForMap("SELECT * FROM app_user WHERE user_id=? FOR UPDATE",a.user_id);
            require(!me.userId.equals(a.user_id) || (a.enabled_flag==1 && "管理员".equals(a.user_role)),"不能停用本人或变更本人角色");
            if(a.enabled_flag==0 || !a.user_role.equals(old.get("user_role"))){
                require(db.queryForObject("SELECT COUNT(*) FROM lab_room WHERE manager_id=?",Integer.class,a.user_id)==0,"请先移交负责的实验室");
                require(db.queryForObject("""
                    SELECT COUNT(*) FROM reservation JOIN device_slot USING(slot_id) WHERE user_id=?
                    AND (booking_status='使用中' OR (end_at>NOW() AND booking_status IN ('待审批','已通过')))""",
                    Integer.class,a.user_id)==0,"该用户还有未结束的预约");
            }
            db.update("UPDATE app_user SET full_name=?,user_no=?,gender=?,user_role=?,enabled_flag=? WHERE user_id=?",
                name,no,a.gender,a.user_role,a.enabled_flag,a.user_id);
        }
    }
    record Reset(String password){}
    @PutMapping("/users/{id}/password")
    void reset(@PathVariable long id,@RequestBody Reset r){
        require(db.update("UPDATE app_user SET password_hash=? WHERE user_id=?",password(r.password),id)==1,"用户不存在");
    }

    record Lab(Long lab_id,String lab_name,String lab_code,String location,long manager_id){}
    @PostMapping("/labs")
    void lab(@RequestBody Lab l){
        var manager=db.queryForMap("SELECT * FROM app_user WHERE user_id=? FOR UPDATE",l.manager_id);
        require("管理员".equals(manager.get("user_role")) && number(manager,"enabled_flag")==1,"请选择在职管理员");
        String name=required(l.lab_name,60),code=required(l.lab_code,24),location=required(l.location,100);
        if(l.lab_id==null) db.update("INSERT INTO lab_room(lab_name,lab_code,location,manager_id) VALUES (?,?,?,?)",name,code,location,l.manager_id);
        else require(db.update("UPDATE lab_room SET lab_name=?,lab_code=?,location=?,manager_id=? WHERE lab_id=?",name,code,location,l.manager_id,l.lab_id)>0,"实验室不存在");
    }

    record Category(Long category_id,String category_name,String description){}
    @PostMapping("/categories")
    void category(@RequestBody Category c){
        String name=required(c.category_name,50),desc=optional(c.description,200);
        if(c.category_id==null) db.update("INSERT INTO device_category(category_name,description) VALUES (?,?)",name,desc);
        else require(db.update("UPDATE device_category SET category_name=?,description=? WHERE category_id=?",name,desc,c.category_id)>0,"类别不存在");
    }

    record Device(Long device_id,String device_name,String asset_no,String model_spec,String device_status,long lab_id,long category_id){}
    @PostMapping("/devices")
    void device(@RequestBody Device d){
        String name=required(d.device_name,80),asset=required(d.asset_no,40),spec=optional(d.model_spec,80);
        String status=required(d.device_status,16);
        if(d.device_id==null){
            require(!status.equals("维修中"),"请通过新增维修保养登记维修");
            db.update("INSERT INTO device(device_name,asset_no,model_spec,device_status,lab_id,category_id) VALUES (?,?,?,?,?,?)",
                name,asset,spec,status,d.lab_id,d.category_id);
        }else{
            var old=db.queryForObject("SELECT device_status FROM device WHERE device_id=? FOR UPDATE",String.class,d.device_id);
            require(status.equals("维修中")=="维修中".equals(old),"请通过维修保养管理变更维修状态");
            db.update("UPDATE device SET device_name=?,asset_no=?,model_spec=?,device_status=?,lab_id=?,category_id=? WHERE device_id=?",
                name,asset,spec,status,d.lab_id,d.category_id,d.device_id);
        }
    }

    @DeleteMapping("/{type}/{id}")
    void delete(@PathVariable String type,@PathVariable long id){
        String sql=switch(type){
            case "categories" -> "DELETE FROM device_category WHERE category_id=?";
            case "labs" -> "DELETE FROM lab_room WHERE lab_id=?";
            case "devices" -> "DELETE FROM device WHERE device_id=?";
            default -> throw new IllegalArgumentException();
        };
        require(db.update(sql,id)==1,"记录不存在");
    }
}
