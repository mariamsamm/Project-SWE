package com.eventsapp.feedback.repository;

import com.eventsapp.feedback.model.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    List<Feedback> findByUserIdOrderByCreatedAtDesc(Long userId);

    /** Every feedback of one event (the event part is always filled when eventId is set). */
    List<Feedback> findByEventIdOrderByCreatedAtDesc(Long eventId);

    /** Every answer that rated the website (with or without an event). */
    List<Feedback> findByWebsiteRatingIsNotNullOrderByCreatedAtDesc();

    /** One event feedback per user per event. */
    boolean existsByUserIdAndEventId(Long userId, Long eventId);

    /** Averages are worked out by the database. AVG skips the rows where the rating is null. */
    @Query("select avg(f.eventRating), avg(f.organizerRating), avg(f.websiteRating), "
            + "avg(f.bookingEaseRating), avg(f.navigationRating), count(f) from Feedback f")
    List<Object[]> averagesForAll();

    @Query("select avg(f.eventRating), avg(f.organizerRating), avg(f.websiteRating), "
            + "avg(f.bookingEaseRating), avg(f.navigationRating), count(f) from Feedback f where f.eventId = :eventId")
    List<Object[]> averagesForEvent(@Param("eventId") Long eventId);

    /** Average organizer rating over a set of events: [avg, count]. Never call it with an empty list. */
    @Query("select avg(f.organizerRating), count(f) from Feedback f "
            + "where f.organizerRating is not null and f.eventId in :eventIds")
    List<Object[]> organizerAverage(@Param("eventIds") List<Long> eventIds);

    long countByEventIdIsNotNull();

    long countByWebsiteRatingIsNotNull();
}