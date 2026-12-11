
public class Item {

    private int itemId;
    private int userId;
    private String itemName;
    private String category;
    private String description;
    private String location;
    private String itemDate;
    private String itemType;
    private String status;

    public Item(int userId, String itemName,
                String category, String description,
                String location, String itemDate,
                String itemType, String status) {

        this.userId = userId;
        this.itemName = itemName;
        this.category = category;
        this.description = description;
        this.location = location;
        this.itemDate = itemDate;
        this.itemType = itemType;
        this.status = status;
    }

    public int getItemId() {
        return itemId;
    }

    public int getUserId() {
        return userId;
    }

    public String getItemName() {
        return itemName;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getItemDate() {
        return itemDate;
    }

    public String getItemType() {
        return itemType;
    }

    public String getStatus() {
        return status;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }
}
