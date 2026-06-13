package com.tainted.counseling.kafka;

/**
 * graph.updated 이벤트 POJO.
 * {eventId, userId, diaryId, nodeCount, occurredAt}
 */
public class GraphUpdatedEvent {
    private String eventId;
    private String userId;
    private String diaryId;
    private int nodeCount;
    private String occurredAt;

    public GraphUpdatedEvent() {}

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getDiaryId() { return diaryId; }
    public void setDiaryId(String diaryId) { this.diaryId = diaryId; }
    public int getNodeCount() { return nodeCount; }
    public void setNodeCount(int nodeCount) { this.nodeCount = nodeCount; }
    public String getOccurredAt() { return occurredAt; }
    public void setOccurredAt(String occurredAt) { this.occurredAt = occurredAt; }
}
