# Car Rental System (ObjectDB + JPA)

IS421 - Object Oriented Database project (car rental website).

**Student(s):**
- Youssef Ashraf Talaat Negm (G2) 105572
- Youssef Osama Ibrahim (G2) 107322
- Mohamed Mostafa Kamal (G2) 108769
- korolos Ibrahim magdy (G2) 104405

Entities: Car, Customer, Rental

## Description
A small car rental system written in Java. Data is stored in an ObjectDB object database
(`carrental.odb`) through the JPA API (`EntityManager`, JPQL). A Swing GUI is included as the bonus.

## Entities (3)
| Entity | Fields | Relations |
|---|---|---|
| `Car` | id, plate, brand, model, year, category, dailyPrice, available | **1 - N** `Rental` |
| `Customer` | id, name, phone, email, licenseNumber | **1 - N** `Rental` |
| `Rental` | id, startDate, endDate, returnDate, totalPrice, status (ACTIVE / RETURNED) | **N - 1** `Car`, **N - 1** `Customer` |

All use `@Entity`, `@Id @GeneratedValue`, `@OneToMany(mappedBy=...)` / `@ManyToOne`.

## CRUD (`RentalService.java`)
Every write uses `EntityManager`: `begin()` -> `persist` / `find` + setters / `remove` -> `commit()`,
and `rollback()` on any exception.
- **Create:** `addCar`, `addCustomer`, `rent` (creates the rental, total = days x daily price, car becomes unavailable)
- **Read:** `find` (`findCar`, `findCustomer`, `findRental`) and `all*` lists
- **Update:** `updateCar`, `updateCustomer`, `returnCar` (closes the rental, car becomes available again)
- **Delete:** `deleteCar`, `deleteCustomer` (refused, with rollback, if there is an active rental)

## JPQL queries
| Kind | Method | Query |
|---|---|---|
| `Query` (untyped) | `q1_plateBrandModel` | `SELECT c.plate, c.brand, c.model FROM Car c` |
| `TypedQuery` + parameter | `q2_carsCheaperThan` | `... WHERE c.dailyPrice < :max` |
| `NamedQuery` + parameter | `q3_carsByCategory` | `Car.byCategory` |
| `NamedQuery` | `q4_availableCars`, `q7_activeRentals` | `Car.available`, `Rental.active` |
| Parameterized `LIKE` | `q5_searchCars` | `LOWER(c.brand) LIKE :t OR LOWER(c.model) LIKE :t` |
| Join / path | `q6_activeRentalsOfCustomer` | `WHERE r.customer.id = :id AND r.status = 'ACTIVE'` |
| `COUNT` | `agg_countCars` | `SELECT COUNT(c) FROM Car c` |
| `SUM` | `agg_totalRevenue` | `SELECT SUM(r.totalPrice) FROM Rental r` |
| `AVG` | `agg_avgDailyPrice` | `SELECT AVG(c.dailyPrice) FROM Car c` |
| `MIN` / `MAX` | `agg_minMaxPrice` | `SELECT MIN(c.dailyPrice), MAX(c.dailyPrice) FROM Car c` |
| `GROUP BY` | `agg_carsPerCategory`, `agg_rentalsPerCustomer` | `... GROUP BY c.category`, `... GROUP BY r.customer.name` |

## GUI (bonus)
`CarRentalApp.java` - Swing window with tabs: **Cars**, **Customers**, **Rentals**
(add / edit / delete / rent / return) and **Queries** (buttons that run the JPQL queries above).

## How to run
Requires a JDK (8 or newer). The ObjectDB and JPA jars are downloaded automatically on first run.

```
./run.sh gui     # Swing GUI (default)
./run.sh demo    # console demo of CRUD data + all queries
./run.sh test    # automatic CRUD / rollback self-check
```
On Windows use `run.bat gui`.
In IntelliJ/Eclipse: add `objectdb-2.9.6.jar` and `javax.persistence-api-2.2.jar` to the classpath and run `CarRentalApp`.

## Project layout (flat, everything in the repo root)
```
Car.java, Customer.java, Rental.java   the 3 entities
RentalService.java                     CRUD + all JPQL queries
CarRentalApp.java                      Swing GUI (bonus)
Main.java                              console demo
CrudTest.java                          self-check
carrental.odb                          the ObjectDB database file (sample data)
run.sh / run.bat                       compile + run (gui | demo | test)
```
