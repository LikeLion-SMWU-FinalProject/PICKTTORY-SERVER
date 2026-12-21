package com.picktori.picktori.member;

import com.picktori.picktori.room.Room;
import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
@Table(
        name = "room_members",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"room_id", "nickname"}
        )
)

public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(nullable = false, length = 10)
    private String nickname;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MemberRole role;

    protected Member() {
    }

    private Member(
            Room room,
            String nickname,
            String passwordHash,
            MemberRole role
    ) {
        this.room = room;
        this.nickname = nickname;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public static Member createHost(
            Room room,
            String nickname,
            String passwordHash
    ) {
        return new Member(room, nickname, passwordHash, MemberRole.HOST);
    }

    public static Member createMember(Room room, String nickname, String passwordHash) {
        return new Member(room, nickname, passwordHash, MemberRole.MEMBER);
    }

}
