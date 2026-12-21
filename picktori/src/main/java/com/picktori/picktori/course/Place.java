package com.picktori.picktori.course;
import jakarta.persistence.*;
import lombok.Getter;
import com.picktori.picktori.member.Member;
@Entity @Getter
public class Place {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="course_id",nullable=false) private Course course;
 @Column(nullable=false,length=100) private String name;
 @Column(length=500) private String address;
 @Column(nullable=false,length=50) private String kakaoPlaceId;
 @Column(length=100) private String recommendation;
 @ManyToOne(fetch=FetchType.LAZY) private Member author;
 private boolean basePlace;
 protected Place(){}
 public Place(Course course,String name,String address){this(course,name,address,"unknown",null,null);}
 public Place(Course course,String name,String address,String kakaoPlaceId,String recommendation,Member author){this.course=course;this.name=name;this.address=address;this.kakaoPlaceId=kakaoPlaceId;this.recommendation=recommendation;this.author=author;}
 public void setBasePlace(boolean value){this.basePlace=value;}
 public void updateRecommendation(String recommendation){this.recommendation=recommendation;}
}
