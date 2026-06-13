package com.tainted.counseling.kafka;

/**
 * post.created 이벤트 POJO.
 * {eventId, postId, userId, category, moodEmoji, occurredAt}
 */
public class PostCreatedEvent {
    private String eventId;
    private String postId;
    private String userId;
    private String category;
    private String moodEmoji;
    private String occurredAt;

    public PostCreatedEvent() {}

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getMoodEmoji() { return moodEmoji; }
    public void setMoodEmoji(String moodEmoji) { this.moodEmoji = moodEmoji; }
    public String getOccurredAt() { return occurredAt; }
    public void setOccurredAt(String occurredAt) { this.occurredAt = occurredAt; }
}
