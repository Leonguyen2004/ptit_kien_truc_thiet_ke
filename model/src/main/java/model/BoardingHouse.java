package model;

import java.util.ArrayList;
import java.util.List;

public class BoardingHouse {
    private String id;
    private String name;
    private String address;
    private List<Room> listRoom = new ArrayList<>();

    public BoardingHouse() {
    }

    public BoardingHouse(String id, String name, String address, List<Room> listRoom) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.listRoom = listRoom != null ? listRoom : new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public List<Room> getListRoom() {
        return listRoom;
    }

    public void setListRoom(List<Room> listRoom) {
        this.listRoom = listRoom != null ? listRoom : new ArrayList<>();
    }

    public void addRoom(Room room) {
        if (room != null) {
            listRoom.add(room);
        }
    }
}
