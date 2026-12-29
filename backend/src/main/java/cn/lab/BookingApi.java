package cn.lab;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api")
class BookingApi {
    private final BookingService service;
    BookingApi(BookingService service){this.service=service;}
    record Slot(long deviceId,LocalDateTime start,LocalDateTime end){}
    record Request(long slotId,String purpose){}

    @PostMapping("/admin/slots")
    void add(@RequestBody Slot s){service.addSlot(s.deviceId,s.start,s.end);}
    @PutMapping("/admin/slots/{id}")
    void toggle(@PathVariable long id,@RequestParam boolean open){service.toggle(id,open);}
    @PostMapping("/student/bookings")
    void book(@AuthenticationPrincipal AppUser user,@RequestBody Request r){service.apply(user.userId,r.slotId,r.purpose);}
    @PostMapping("/bookings/{id}")
    void change(@AuthenticationPrincipal AppUser me,@PathVariable long id,@RequestBody BookingService.Action action){
        service.change(me,id,action);
    }
}
