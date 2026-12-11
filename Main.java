
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        ItemService service = new ItemService();

        int choice;

        do {
            System.out.println("\n===== CAMPUS LOST AND FOUND =====");
            System.out.println("1. Add Item");
            System.out.println("2. View All Items");
            System.out.println("3. Update Item Status");
            System.out.println("4. Delete Item");
            System.out.println("5. Exit");
            System.out.print("Enter your choice: ");

            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {

                case 1:
                    System.out.print("Enter your user ID: ");
                    int userId = sc.nextInt();
                    sc.nextLine();

                    System.out.print("Enter item name: ");
                    String name = sc.nextLine();

                    System.out.print("Enter category: ");
                    String category = sc.nextLine();

                    System.out.print("Enter description: ");
                    String description = sc.nextLine();

                    System.out.print("Enter location: ");
                    String location = sc.nextLine();

                    System.out.print("Enter item date (YYYY-MM-DD): ");
                    String itemDate = sc.nextLine();

                    System.out.print("Enter item type (LOST/FOUND): ");
                    String itemType = sc.nextLine();

                    System.out.print("Enter status: ");
                    String status = sc.nextLine();

                    Item item = new Item(
                        userId, name, category, description,
                        location, itemDate, itemType, status
                    );

                    service.addItem(item);
                    break;

                case 2:
                    service.viewItems();
                    break;

                case 3:
                    System.out.print("Enter Item ID to update: ");
                    int updateId = sc.nextInt();
                    sc.nextLine();

                    System.out.print("Enter new status: ");
                    String newStatus = sc.nextLine();

                    service.updateItemStatus(updateId, newStatus);
                    break;

                case 4:
                    System.out.print("Enter Item ID to delete: ");
                    int deleteId = sc.nextInt();
                    sc.nextLine();

                    service.deleteItem(deleteId);
                    break;

                case 5:
                    System.out.println("Thank you for using our portal!");
                    break;

                default:
                    System.out.println("Invalid choice!");
            }

        } while (choice != 5);

        sc.close();
    }
}
