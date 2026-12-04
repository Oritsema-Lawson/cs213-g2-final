package clinic.model;

import clinic.model.enums.RoomType;

public class Room {
    private String roomNum;
    private RoomType roomType;
    private boolean available;

    public Room(String roomNum, RoomType roomType, boolean available) {
        setRoomNum(roomNum);
        setRoomType(roomType);
        this.available = available;
    }

    public String getRoomNum() { return roomNum; }
    public RoomType getRoomType() { return roomType; }
    public boolean isAvailable() { return available; }

    public final void setRoomNum(String roomNum) {
        if (roomNum == null || roomNum.isBlank()) {
            throw new IllegalArgumentException("Room number cannot be blank or null.");
        }
        this.roomNum = roomNum.strip();
    }

    public final void setRoomType(RoomType roomType) {
        if (roomType == null) {
            throw new IllegalArgumentException("Room type cannot be null.");
        }
        this.roomType = roomType;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public String toString() {
        return roomNum + " (" + roomType + (available ? ", Free" : ", Busy") + ")";
    }
}
