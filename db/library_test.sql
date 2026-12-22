-- library_test so that an existing "library" database is never touched.
-- Running this file again resets the test data.
DROP DATABASE IF EXISTS library_test;
CREATE DATABASE library_test DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE library_test;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `admin` (
                         `AID` varchar(60) NOT NULL,
                         `userID` int NOT NULL,
                         PRIMARY KEY (`AID`),
                         UNIQUE KEY `AID` (`AID`),
                         KEY `userID` (`userID`),
                         CONSTRAINT `admin_ibfk_1` FOREIGN KEY (`userID`) REFERENCES `user` (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `books` (
                         `ISBN` varchar(60) NOT NULL,
                         `Title` varchar(60) NOT NULL,
                         `Author` varchar(60) NOT NULL,
                         `Genre` varchar(60) NOT NULL,
                         `PublishYear` int DEFAULT NULL,
                         `Availability` tinyint(1) NOT NULL,
                         PRIMARY KEY (`ISBN`),
                         UNIQUE KEY `ISBN` (`ISBN`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `borrowed` (
                            `BorrowID` varchar(60) NOT NULL,
                            `CID` varchar(60) NOT NULL,
                            `BorrowDate` datetime NOT NULL,
                            `ReturnDate` datetime NOT NULL,
                            `ISBN` varchar(60) NOT NULL,
                            PRIMARY KEY (`BorrowID`),
                            UNIQUE KEY `BorrowID` (`BorrowID`),
                            KEY `ISBN` (`ISBN`),
                            KEY `CID` (`CID`),
                            CONSTRAINT `borrowed_ibfk_1` FOREIGN KEY (`ISBN`) REFERENCES `books` (`ISBN`),
                            CONSTRAINT `borrowed_ibfk_2` FOREIGN KEY (`CID`) REFERENCES `customer` (`CID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `customer` (
                            `CID` varchar(60) NOT NULL,
                            `userID` int NOT NULL,
                            `MembershipID` varchar(60) NOT NULL,
                            `MembershipDate` date DEFAULT NULL,
                            `MembershipEndDate` date DEFAULT NULL,
                            PRIMARY KEY (`CID`),
                            UNIQUE KEY `CID` (`CID`),
                            KEY `userID` (`userID`),
                            KEY `MembershipID` (`MembershipID`),
                            CONSTRAINT `customer_ibfk_1` FOREIGN KEY (`userID`) REFERENCES `user` (`ID`),
                            CONSTRAINT `customer_ibfk_2` FOREIGN KEY (`MembershipID`) REFERENCES `membership` (`MID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `invoice` (
                           `InID` varchar(60) NOT NULL,
                           `Date` date DEFAULT NULL,
                           `Amount` double NOT NULL,
                           `AID` varchar(60) NOT NULL,
                           `CID` varchar(60) NOT NULL,
                           PRIMARY KEY (`InID`),
                           UNIQUE KEY `InID` (`InID`),
                           KEY `AID` (`AID`),
                           KEY `CID` (`CID`),
                           CONSTRAINT `invoice_ibfk_1` FOREIGN KEY (`AID`) REFERENCES `admin` (`AID`),
                           CONSTRAINT `invoice_ibfk_2` FOREIGN KEY (`CID`) REFERENCES `customer` (`CID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `membership` (
                              `MID` varchar(60) NOT NULL,
                              `MembershipType` varchar(60) NOT NULL,
                              `MembershipCost` double NOT NULL,
                              PRIMARY KEY (`MID`),
                              UNIQUE KEY `MID` (`MID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `reservations` (
                                `ReservationID` varchar(60) NOT NULL,
                                `CID` varchar(60) NOT NULL,
                                `ISBN` varchar(60) NOT NULL,
                                `ReservedDate` date NOT NULL,
                                `Status` varchar(20) NOT NULL DEFAULT 'Pending',
                                PRIMARY KEY (`ReservationID`),
                                KEY `CID` (`CID`),
                                KEY `ISBN` (`ISBN`),
                                CONSTRAINT `reservations_ibfk_1` FOREIGN KEY (`CID`) REFERENCES `customer` (`CID`) ON DELETE RESTRICT ON UPDATE RESTRICT,
                                CONSTRAINT `reservations_ibfk_2` FOREIGN KEY (`ISBN`) REFERENCES `books` (`ISBN`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user` (
                        `ID` int NOT NULL AUTO_INCREMENT,
                        `Username` varchar(50) NOT NULL,
                        `Password` varchar(255) DEFAULT NULL,
                        `Email` varchar(50) NOT NULL,
                        `PhoneNumber` varchar(30) NOT NULL,
                        `Role` varchar(50) NOT NULL,
                        `CreatedAt` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (`ID`),
                        UNIQUE KEY `Username` (`Username`),
                        UNIQUE KEY `Email` (`Email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- Every test user has the password Test@1234 (stored as a BCrypt hash, like the application does).
INSERT INTO user (ID, Username, Password, Email, PhoneNumber, Role) VALUES
                                                                        (1, 'admin_test', '$2a$10$WlyoqJho8Tt6LHYN0PmSc.ISprwcSI7XeWPETLnfs3kYYjFB9S8Fi', 'admin@test.local', '0690000001', 'ADMIN'),
                                                                        (2, 'premium_test', '$2a$10$WlyoqJho8Tt6LHYN0PmSc.ISprwcSI7XeWPETLnfs3kYYjFB9S8Fi', 'premium@test.local', '0690000002', 'CUSTOMER'),
                                                                        (3, 'standard_test', '$2a$10$WlyoqJho8Tt6LHYN0PmSc.ISprwcSI7XeWPETLnfs3kYYjFB9S8Fi', 'standard@test.local', '0690000003', 'CUSTOMER');
INSERT INTO admin (AID, userID) VALUES ('AID-TEST-1', 1);
INSERT INTO membership (MID, MembershipType, MembershipCost) VALUES
                                                                 ('MID-TEST-1', 'Premium', 0), ('MID-TEST-2', 'Standard', 0);
INSERT INTO customer (CID, userID, MembershipID) VALUES
                                                     ('CID-TEST-1', 2, 'MID-TEST-1'), ('CID-TEST-2', 3, 'MID-TEST-2');

INSERT INTO books (ISBN, Title, Author, Genre, PublishYear, Availability) VALUES
                                                                              ('TEST-001', '1984', 'George Orwell', 'Dystopian', 1949, true),
                                                                              ('TEST-002', 'Clean Code', 'Robert C. Martin', 'Software', 2008, true),
                                                                              ('TEST-003', 'The Hobbit', 'J.R.R. Tolkien', 'Fantasy', 1937, true),
                                                                              ('TEST-004', 'Dune', 'Frank Herbert', 'Science Fiction', 1965, false),
                                                                              ('TEST-005', 'Broken April', 'Ismail Kadare', 'Fiction', 1978, false),
                                                                              ('TEST-006', 'Refactoring', 'Martin Fowler', 'Software', 1999, true);

-- Dune is on loan and reserved; Broken April is 4 days overdue.
INSERT INTO borrowed (BorrowID, CID, BorrowDate, ReturnDate, ISBN) VALUES
                                                                       ('BOR-TEST-1', 'CID-TEST-1', CURDATE() - INTERVAL 2 DAY, CURDATE() + INTERVAL 5 DAY, 'TEST-004'),
                                                                       ('BOR-TEST-2', 'CID-TEST-2', CURDATE() - INTERVAL 14 DAY, CURDATE() - INTERVAL 4 DAY, 'TEST-005');
INSERT INTO reservations (ReservationID, CID, ISBN, ReservedDate, Status) VALUES
    ('RES-TEST-1', 'CID-TEST-2', 'TEST-004', CURDATE(), 'Pending');

CREATE USER IF NOT EXISTS 'library_tester'@'localhost' IDENTIFIED BY 'library_test_pw';
GRANT ALL PRIVILEGES ON library_test.* TO 'library_tester'@'localhost';
SELECT 'library_test is ready' AS Result, COUNT(*) AS Books FROM books;