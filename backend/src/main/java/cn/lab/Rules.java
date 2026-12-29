package cn.lab;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.Map;

final class Rules {
    private Rules(){}
    static void require(boolean ok,String message){
        if(!ok) throw new ResponseStatusException(HttpStatus.CONFLICT,message);
    }
    static String required(String s,int max){
        if(s==null || s.isBlank() || s.strip().length()>max)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请输入 1 至 "+max+" 个字符");
        return s.strip();
    }
    static String optional(String s,int max){
        return s==null || s.isBlank()?null:required(s,max);
    }
    static long number(Map<String,Object> row,String key){
        return ((Number)row.get(key)).longValue();
    }
    static String password(String s){
        if(s==null || s.length()<8 || s.isBlank() || s.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"密码至少 8 位，最多 72 字节");
        return Auth.encoder.encode(s);
    }
}
