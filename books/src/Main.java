import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

class AnimalNotFoundException extends Exception {
    public AnimalNotFoundException(String message) {
        super(message);
    }
}

interface ZooRepository {
    void addAnimal(Animal animal);
    List<Animal> getAllAnimals();
    Animal getAnimalById(int id) throws AnimalNotFoundException;
    void updateAnimalAge(int id, int newAge) throws AnimalNotFoundException;
    void deleteAnimal(int id) throws AnimalNotFoundException;
}

abstract class Animal {
    private int id;
    private String name;
    private String species;
    private int age;

    public Animal(int id, String name, String species, int age) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.age = age;
    }

    public Animal(String name, String species, int age) {
        this(0, name, species, age);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSpecies() { return species; }
    public void setSpecies(String species) { this.species = species; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public abstract String getCategory();

    public void displayInfo() {
        System.out.println("ID: " + id + " | Name: " + name + " | Species: " + species + " | Age: " + age + " years");
    }
}

class Mammal extends Animal {
    private String furColor;

    public Mammal(int id, String name, String species, int age, String furColor) {
        super(id, name, species, age);
        this.furColor = furColor;
    }

    public Mammal(String name, String species, int age, String furColor) {
        super(name, species, age);
        this.furColor = furColor;
    }

    public String getFurColor() { return furColor; }

    @Override
    public String getCategory() {
        return "MAMMAL";
    }

    @Override
    public void displayInfo() {
        super.displayInfo();
        System.out.println("   [Category: Mammal | Fur Color: " + furColor + "]");
    }
}

class Bird extends Animal {
    private double wingspan;

    public Bird(int id, String name, String species, int age, double wingspan) {
        super(id, name, species, age);
        this.wingspan = wingspan;
    }

    public Bird(String name, String species, int age, double wingspan) {
        super(name, species, age);
        this.wingspan = wingspan;
    }

    public double getWingspan() { return wingspan; }

    @Override
    public String getCategory() {
        return "BIRD";
    }

    @Override
    public void displayInfo() {
        super.displayInfo();
        System.out.println("   [Category: Bird | Wingspan: " + wingspan + " m]");
    }
}

class DatabaseZooRepository implements ZooRepository {
    private static final String URL = "jdbc:h2:./zoo;AUTO_SERVER=TRUE";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    public DatabaseZooRepository() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            String createTableSQL = "CREATE TABLE IF NOT EXISTS animals (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(50) NOT NULL, " +
                    "species VARCHAR(50) NOT NULL, " +
                    "age INT NOT NULL, " +
                    "category VARCHAR(20) NOT NULL, " +
                    "fur_color VARCHAR(30) DEFAULT '', " +
                    "wingspan DOUBLE DEFAULT 0.0)";
            stmt.execute(createTableSQL);
        } catch (SQLException e) {
            System.out.println("Database initialization error: " + e.getMessage());
        }
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    @Override
    public void addAnimal(Animal animal) {
        String sql = "INSERT INTO animals (name, species, age, category, fur_color, wingspan) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, animal.getName());
            pstmt.setString(2, animal.getSpecies());
            pstmt.setInt(3, animal.getAge());
            pstmt.setString(4, animal.getCategory());

            if (animal instanceof Mammal) {
                pstmt.setString(5, ((Mammal) animal).getFurColor());
                pstmt.setDouble(6, 0.0);
            } else if (animal instanceof Bird) {
                pstmt.setString(5, "");
                pstmt.setDouble(6, ((Bird) animal).getWingspan());
            }

            pstmt.executeUpdate();
            System.out.println(">>> Animal successfully added to database!");
        } catch (SQLException e) {
            System.out.println("Database insert error: " + e.getMessage());
        }
    }

    @Override
    public List<Animal> getAllAnimals() {
        List<Animal> list = new ArrayList<>();
        String sql = "SELECT * FROM animals";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                String species = rs.getString("species");
                int age = rs.getInt("age");
                String category = rs.getString("category");

                Animal animal;
                if ("MAMMAL".equals(category)) {
                    String fur = rs.getString("fur_color");
                    animal = new Mammal(id, name, species, age, fur);
                } else {
                    double wingspan = rs.getDouble("wingspan");
                    animal = new Bird(id, name, species, age, wingspan);
                }
                list.add(animal);
            }
        } catch (SQLException e) {
            System.out.println("Database fetch error: " + e.getMessage());
        }
        return list;
    }

    @Override
    public Animal getAnimalById(int id) throws AnimalNotFoundException {
        String sql = "SELECT * FROM animals WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String name = rs.getString("name");
                String species = rs.getString("species");
                int age = rs.getInt("age");
                String category = rs.getString("category");

                if ("MAMMAL".equals(category)) {
                    return new Mammal(id, name, species, age, rs.getString("fur_color"));
                } else {
                    return new Bird(id, name, species, age, rs.getDouble("wingspan"));
                }
            } else {
                throw new AnimalNotFoundException("Animal with ID " + id + " not found!");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return null;
    }

    @Override
    public void updateAnimalAge(int id, int newAge) throws AnimalNotFoundException {
        getAnimalById(id);

        String sql = "UPDATE animals SET age = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, newAge);
            pstmt.setInt(2, id);
            pstmt.executeUpdate();
            System.out.println(">>> Age successfully updated!");
        } catch (SQLException e) {
            System.out.println("Database update error: " + e.getMessage());
        }
    }

    @Override
    public void deleteAnimal(int id) throws AnimalNotFoundException {
        getAnimalById(id);

        String sql = "DELETE FROM animals WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            pstmt.executeUpdate();
            System.out.println(">>> Animal successfully deleted!");
        } catch (SQLException e) {
            System.out.println("Database delete error: " + e.getMessage());
        }
    }
}

public class Main {
    public static void main(String[] args) {
        ZooRepository repo = new DatabaseZooRepository();
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\n=== ZOO MANAGEMENT SYSTEM ===");
            System.out.println("1. Show all animals");
            System.out.println("2. Add new animal");
            System.out.println("3. Find animal by ID");
            System.out.println("4. Update animal age");
            System.out.println("5. Delete animal");
            System.out.println("6. Exit");
            System.out.print("Select an option (1-6): ");

            if (!scanner.hasNextInt()) {
                System.out.println("Please enter a valid number!");
                scanner.next();
                continue;
            }

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1:
                    System.out.println("\n--- Animal List ---");
                    List<Animal> animals = repo.getAllAnimals();
                    if (animals.isEmpty()) {
                        System.out.println("Database is empty.");
                    } else {
                        for (Animal a : animals) {
                            a.displayInfo();
                        }
                    }
                    break;

                case 2:
                    System.out.println("\n--- Add Animal ---");
                    System.out.print("Select category (1 - Mammal, 2 - Bird): ");
                    int typeChoice = scanner.nextInt();
                    scanner.nextLine();

                    System.out.print("Name: ");
                    String name = scanner.nextLine();
                    System.out.print("Species: ");
                    String species = scanner.nextLine();
                    System.out.print("Age: ");
                    int age = scanner.nextInt();
                    scanner.nextLine();

                    if (typeChoice == 1) {
                        System.out.print("Fur Color: ");
                        String furColor = scanner.nextLine();
                        repo.addAnimal(new Mammal(name, species, age, furColor));
                    } else if (typeChoice == 2) {
                        System.out.print("Wingspan (m): ");
                        double wingspan = scanner.nextDouble();
                        repo.addAnimal(new Bird(name, species, age, wingspan));
                    } else {
                        System.out.println("Invalid category selection.");
                    }
                    break;

                case 3:
                    System.out.print("\nEnter animal ID: ");
                    int searchId = scanner.nextInt();
                    try {
                        Animal a = repo.getAnimalById(searchId);
                        System.out.println("--- Search Result ---");
                        a.displayInfo();
                    } catch (AnimalNotFoundException e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                    break;

                case 4:
                    System.out.print("\nEnter animal ID: ");
                    int updateId = scanner.nextInt();
                    System.out.print("Enter new age: ");
                    int newAge = scanner.nextInt();
                    try {
                        repo.updateAnimalAge(updateId, newAge);
                    } catch (AnimalNotFoundException e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                    break;

                case 5:
                    System.out.print("\nEnter animal ID to delete: ");
                    int deleteId = scanner.nextInt();
                    try {
                        repo.deleteAnimal(deleteId);
                    } catch (AnimalNotFoundException e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                    break;

                case 6:
                    System.out.println("Program terminated. Goodbye!");
                    scanner.close();
                    return;

                default:
                    System.out.println("Invalid option! Please select between 1 and 6.");
            }
        }
    }
}