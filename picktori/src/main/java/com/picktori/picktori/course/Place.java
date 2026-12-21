package com.picktori.picktori.course;
import jakarta.persistence.*;
import lombok.Getter;
@Entity @Getter
public class Place {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="course_id",nullable=false) private Course course;
 @Column(nullable=false,length=100) private String name;
 @Column(length=500) private String address;
 private boolean basePlace;
 protected Place(){}
 public Place(Course course,String name,String address){this.course=course;this.name=name;this.address=address;}
 public void setBasePlace(boolean value){this.basePlace=value;}
}
