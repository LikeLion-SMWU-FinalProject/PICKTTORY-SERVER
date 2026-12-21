package com.picktori.picktori.course;
import com.picktori.picktori.room.Room;
import jakarta.persistence.*;
import lombok.Getter;
@Entity @Getter
public class Course {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="room_id",nullable=false) private Room room;
 @Column(nullable=false,length=50) private String name;
 protected Course(){}
 public Course(Room room,String name){this.room=room;this.name=name;}
 public void rename(String name){this.name=name;}
}
