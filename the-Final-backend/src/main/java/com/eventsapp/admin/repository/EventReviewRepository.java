package com.eventsapp.admin.repository;

import com.eventsapp.admin.model.EventReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventReviewRepository extends JpaRepository<EventReview, Long> {

    List<EventReview> findByEventIdOrderByReviewedAtAscIdAsc(Long eventId);
}
