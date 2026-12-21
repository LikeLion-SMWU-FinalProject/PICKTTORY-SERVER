package com.picktori.picktori.pick;

import com.picktori.picktori.member.Member;
import com.picktori.picktori.room.Room;
import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "member_id"}))
public class PickingParticipant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Room room;
    @ManyToOne(optional = false)
    private Member member;

    protected PickingParticipant() {
    }

    public PickingParticipant(Room room, Member member) {
        this.room = room;
        this.member = member;
    }
}
