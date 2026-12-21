package com.picktori.picktori.pick;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface VoteRepository extends JpaRepository<Vote, Long> {
    List<Vote> findAllByMemberId(Long id);

    long countByPlaceId(Long id);

    void deleteAllByMemberId(Long id);
}
