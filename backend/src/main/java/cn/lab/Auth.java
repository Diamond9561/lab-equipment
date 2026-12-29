package cn.lab;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.io.IOException;
import java.util.*;
import javax.crypto.SecretKey;

@RestController
class Auth {
    private final UserMapper users;
    private final SecretKey key=Keys.secretKeyFor(SignatureAlgorithm.HS256);
    static final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder(12);

    Auth(UserMapper users){this.users=users;}

    record StudentRegistration(String userNo,String fullName,String password){}

    @PostMapping("/api/register")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@RequestBody StudentRegistration input){
        String no=Rules.required(input.userNo(),24);
        if(!no.matches("[a-zA-Z0-9]+"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"学号只能包含数字和英文字母");
        var user=new AppUser();
        user.userNo=no;
        user.fullName=Rules.required(input.fullName(),40);
        user.userRole="学生";
        user.enabledFlag=1;
        user.passwordHash=Rules.password(input.password());
        try{
            users.insert(user);
        }catch(DuplicateKeyException e){
            throw new ResponseStatusException(HttpStatus.CONFLICT,"该学号已注册，请直接登录或联系管理员");
        }
    }

    record Login(String userNo,String password){}
    @PostMapping("/api/login")
    Map<String,Object> login(@RequestBody Login input){
        var user=users.selectOne(new QueryWrapper<AppUser>().eq("user_no",input.userNo()));
        if(user==null || user.enabledFlag!=1 || input.password()==null || !encoder.matches(input.password(),user.passwordHash))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"账号或密码错误，或账号已停用");
        var jwt=Jwts.builder().setSubject(user.userId.toString())
                .claim("version",version(user)).setExpiration(new Date(System.currentTimeMillis()+8*3600000L))
                .signWith(key).compact();
        return Map.of("token",jwt,"user",user);
    }

    // 更改密码或角色后，旧登录凭据失效
    private String version(AppUser user){
        return UUID.nameUUIDFromBytes((user.passwordHash+user.userRole).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    }

    @Bean
    SecurityFilterChain filter(HttpSecurity http) throws Exception {
        return http.csrf(c->c.disable())
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a->a.requestMatchers("/api/login","/api/register","/error","/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/student/**").hasRole("STUDENT")
                .requestMatchers("/api/**").authenticated().anyRequest().permitAll())
            .exceptionHandling(e->e.authenticationEntryPoint((r,s,x)->s.setStatus(401))
                .accessDeniedHandler((r,s,x)->s.setStatus(403)))
            .addFilterBefore(new OncePerRequestFilter(){
                protected void doFilterInternal(HttpServletRequest r,HttpServletResponse s,FilterChain chain)
                    throws IOException,ServletException {
                    String header=r.getHeader("Authorization");
                    if(header!=null && header.startsWith("Bearer ")) {
                        try {
                            var claims=Jwts.parserBuilder().setSigningKey(key).build()
                                .parseClaimsJws(header.substring(7)).getBody();
                            var user=users.selectById(Long.valueOf(claims.getSubject()));
                            if(user!=null && user.enabledFlag==1 && version(user).equals(claims.get("version")))
                                SecurityContextHolder.getContext().setAuthentication(
                                    new UsernamePasswordAuthenticationToken(user,null,List.of(
                                    new SimpleGrantedAuthority(user.admin()?"ROLE_ADMIN":"ROLE_STUDENT"))));
                        } catch(JwtException | IllegalArgumentException ignored) { /* 未认证 */ }
                    }
                    chain.doFilter(r,s);
                }
            },UsernamePasswordAuthenticationFilter.class).build();
    }
}
