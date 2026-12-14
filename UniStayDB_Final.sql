CREATE SCHEMA IF NOT EXISTS unistay AUTHORIZATION postgres;

CREATE TYPE unistay."genderType" AS ENUM ('M', 'F');
CREATE TYPE unistay."allocationType" AS ENUM ('UNIT', 'ROOM', 'PLACE');

-- 1. OWNER Table
CREATE TABLE unistay."OWNER" (
    "ssn" VARCHAR(20) PRIMARY KEY,
    "firstName" VARCHAR(50) NOT NULL,
    "midName" VARCHAR(50),
    "lastName" VARCHAR(50) NOT NULL,
    "gender" unistay."genderType",
    "phone" VARCHAR(20) NOT NULL,
    "secondaryPhone" VARCHAR(20),
    "email" VARCHAR(100),
    "city" VARCHAR(50) NOT NULL,
    "area" VARCHAR(100),
    "street" VARCHAR(100),
    "landmark" VARCHAR(150),
    "bankAccount" VARCHAR(50)
);

-- 2. BUILDING Table
CREATE TABLE unistay."BUILDING" (
    "buildingId" VARCHAR(20) PRIMARY KEY,
    "buildingName" VARCHAR(100) NOT NULL,
    "city" VARCHAR(50) NOT NULL,
    "area" VARCHAR(100),
    "street" VARCHAR(100),
    "landmark" VARCHAR(150),
    "nearestCampus" VARCHAR(100) NOT NULL,
    "studentCategory" VARCHAR(20) NOT NULL,
    "totalFloors" INT NOT NULL CHECK ("totalFloors" > 0),
    "hasFamilyAccommodation" BOOLEAN NOT NULL DEFAULT FALSE,
    "securityPhone" VARCHAR(20),
    "hasElevator" BOOLEAN NOT NULL DEFAULT FALSE,
    "nearestGate" VARCHAR(100),
    "distanceToCampusMeters" INT CHECK ("distanceToCampusMeters" >= 0),
    "imageUrl" VARCHAR(500),
    "hasParking" BOOLEAN NOT NULL DEFAULT FALSE,
    "walkMinutesToCampus" INT CHECK ("walkMinutesToCampus" >= 0),
    "ownerSsn" VARCHAR(20) NOT NULL, 
    CONSTRAINT fk_building_owner FOREIGN KEY ("ownerSsn") REFERENCES unistay."OWNER" ("ssn")
);

-- 3. STAFF Table
CREATE TABLE unistay."STAFF" (
    "staffId" VARCHAR(20) PRIMARY KEY,
    "username" VARCHAR(50) UNIQUE NOT NULL,
    "passwordHash" VARCHAR(255) NOT NULL,
    "firstName" VARCHAR(50) NOT NULL,
    "midName" VARCHAR(50),
    "lastName" VARCHAR(50) NOT NULL,
    "city" VARCHAR(50),
    "area" VARCHAR(100),
    "street" VARCHAR(100),
    "landmark" VARCHAR(150),
    "phone" VARCHAR(20),
    "email" VARCHAR(100),
    "position" VARCHAR(50) NOT NULL,
    "hireDate" DATE NOT NULL,
    "lastLoginDate" TIMESTAMP,
    "status" VARCHAR(20) NOT NULL
);

-- 4. GUARANTOR Table
CREATE TABLE unistay."GUARANTOR" (
    "ssn" VARCHAR(20) PRIMARY KEY,
    "firstName" VARCHAR(50) NOT NULL,
    "midName" VARCHAR(50),
    "lastName" VARCHAR(50) NOT NULL,
    "phone" VARCHAR(20) NOT NULL,
    "jobTitle" VARCHAR(100),
    "city" VARCHAR(50) NOT NULL,
    "area" VARCHAR(100),
    "street" VARCHAR(100),
    "landmark" VARCHAR(150)
);

-- 5. STUDENT Table
CREATE TABLE unistay."STUDENT" (
    "studentId" VARCHAR(20) PRIMARY KEY,
    "ssn" VARCHAR(20) UNIQUE NOT NULL,
    "firstName" VARCHAR(50) NOT NULL,
    "midName" VARCHAR(50),
    "lastName" VARCHAR(50) NOT NULL,
    "gender" unistay."genderType",
    "major" VARCHAR(100),
    "academicYear" INT,
    "campus" VARCHAR(100),
    "city" VARCHAR(50) NOT NULL,
    "area" VARCHAR(100),
    "street" VARCHAR(100),
    "landmark" VARCHAR(150),
    "phone" VARCHAR(20) NOT NULL,
    "email" VARCHAR(100),
    "status" VARCHAR(20) NOT NULL,
    "guarantorSsn" VARCHAR(20),
    "guarantorRelationship" VARCHAR(50),
    CONSTRAINT fk_student_guarantor FOREIGN KEY ("guarantorSsn") REFERENCES unistay."GUARANTOR" ("ssn")
);

-- 6. MANAGEMENT AGREEMENT Table
CREATE TABLE unistay."MANAGEMENT_AGREEMENT" (
    "agreementId" VARCHAR(20) PRIMARY KEY,
    "agreementNumber" VARCHAR(50) UNIQUE NOT NULL,
    "startDate" DATE NOT NULL,
    "endDate" DATE NOT NULL,
    "commissionPercentage" NUMERIC(5,2) CHECK ("commissionPercentage" >= 0 AND "commissionPercentage" <= 100),
    "payoutTerms" VARCHAR(100),
    "status" VARCHAR(20) NOT NULL,
    "autoRenewal" BOOLEAN NOT NULL DEFAULT FALSE,
    "contractPdfUrl" VARCHAR(500),
    "termsAndConditions" TEXT,
    "ownerSsn" VARCHAR(20) NOT NULL,
    CONSTRAINT chk_mgt_dates CHECK ("endDate" > "startDate"),
    CONSTRAINT fk_management_owner FOREIGN KEY ("ownerSsn") REFERENCES unistay."OWNER" ("ssn")
);

-- 7. HOUSING UNIT Table
CREATE TABLE unistay."HOUSING_UNIT" (
    "unitId" VARCHAR(20) PRIMARY KEY,
    "unitNumber" VARCHAR(50) NOT NULL,
    "floor" INT NOT NULL,
    "unitType" VARCHAR(50) NOT NULL,
    "areaSqm" NUMERIC(8,2) NOT NULL,
    "roomCount" INT NOT NULL CHECK ("roomCount" >= 1),
    "bathroomCount" INT NOT NULL CHECK ("bathroomCount" >= 0),
    "approvedTotalCapacity" INT NOT NULL CHECK ("approvedTotalCapacity" >= 1),
    "rentalBasis" VARCHAR(20) NOT NULL,
    "rentAmount" NUMERIC(10,2) CHECK ("rentAmount" > 0),
    "currency" VARCHAR(10) NOT NULL,
    "paymentPeriod" VARCHAR(20) NOT NULL,
    "waterMeterNo" VARCHAR(50),
    "electricityMeterNo" VARCHAR(50),
    "waterTankCount" INT CHECK ("waterTankCount" >= 0),
    "hasInternet" BOOLEAN NOT NULL DEFAULT FALSE,
    "internetSubscriptionNo" VARCHAR(50),
    "internetSpeed" VARCHAR(50),
    "hasGeneralBalcony" BOOLEAN NOT NULL DEFAULT FALSE,
    "isAvailable" BOOLEAN NOT NULL DEFAULT TRUE,
    "approvalStatus" VARCHAR(20) NOT NULL,
    "imageUrl" VARCHAR(500),
    "readinessStatus" VARCHAR(20) NOT NULL,
    "allowsSmoking" BOOLEAN NOT NULL DEFAULT FALSE,
    "allowsPets" BOOLEAN NOT NULL DEFAULT FALSE,
    "buildingId" VARCHAR(20) NOT NULL,
    "agreementId" VARCHAR(20) NOT NULL,
    CONSTRAINT fk_unit_building FOREIGN KEY ("buildingId") REFERENCES unistay."BUILDING" ("buildingId"),
    CONSTRAINT fk_unit_agreement FOREIGN KEY ("agreementId") REFERENCES unistay."MANAGEMENT_AGREEMENT" ("agreementId"),
    CONSTRAINT uq_unitNumber_building UNIQUE ("unitNumber", "buildingId")
);

-- 8. ROOM Table
CREATE TABLE unistay."ROOM" (
    "roomId" VARCHAR(20) PRIMARY KEY,
    "roomNumber" VARCHAR(50) NOT NULL,
    "approvedCapacity" INT NOT NULL CHECK ("approvedCapacity" IN (1, 2)),
    "currentOccupants" INT NOT NULL DEFAULT 0,
    "areaSqm" NUMERIC(8,2) NOT NULL,
    "hasPrivateBathroom" BOOLEAN NOT NULL DEFAULT FALSE,
    "hasPrivateBalcony" BOOLEAN NOT NULL DEFAULT FALSE,
    "viewType" VARCHAR(50),
    "imageUrl" VARCHAR(500),
    "isAvailable" BOOLEAN NOT NULL DEFAULT TRUE,
    "readinessStatus" VARCHAR(20) NOT NULL,
    "placeRent" NUMERIC(10,2) CHECK ("placeRent" > 0),
    "unitId" VARCHAR(20) NOT NULL,
    CONSTRAINT fk_room_unit FOREIGN KEY ("unitId") REFERENCES unistay."HOUSING_UNIT" ("unitId") ON DELETE CASCADE,
    CONSTRAINT uq_roomNumber_unit UNIQUE ("roomNumber", "unitId")
);

-- 9. FACILITY AND CONDITION Table
CREATE TABLE unistay."FACILITY_AND_CONDITION" (
    "facilityId" VARCHAR(20) PRIMARY KEY,
    "title" VARCHAR(100) NOT NULL,
    "category" VARCHAR(50) NOT NULL,
    "quantity" INT NOT NULL CHECK ("quantity" > 0),
    "itemCondition" VARCHAR(50) NOT NULL,
    "isMandatoryRule" BOOLEAN NOT NULL DEFAULT FALSE,
    "violationPenalty" NUMERIC(10,2) CHECK ("violationPenalty" >= 0),
    "description" TEXT,
    "unitId" VARCHAR(20) NOT NULL,
    "staffId" VARCHAR(20) NOT NULL,
    CONSTRAINT fk_facility_unit FOREIGN KEY ("unitId") REFERENCES unistay."HOUSING_UNIT" ("unitId"),
    CONSTRAINT fk_facility_staff FOREIGN KEY ("staffId") REFERENCES unistay."STAFF" ("staffId")
);

-- 10. HOUSING REQUEST Table
CREATE TABLE unistay."HOUSING_REQUEST" (
    "requestId" VARCHAR(20) PRIMARY KEY,
    "preferredCampus" VARCHAR(100),
    "preferredArea" VARCHAR(100),
    "maxWalkMinutes" INT,
    "preferredRentalBasis" VARCHAR(20),
    "preferredRoomType" VARCHAR(50),
    "maxBudget" NUMERIC(10,2) NOT NULL,
    "currency" VARCHAR(10) NOT NULL,
    "paymentPeriod" VARCHAR(20) NOT NULL,
    "requiresElevator" BOOLEAN,
    "requiresParking" BOOLEAN,
    "allowsSmoking" BOOLEAN,
    "allowsPets" BOOLEAN,
    "preferredRoommateMajor" VARCHAR(100),
    "moveInDate" DATE NOT NULL,
    "moveOutDate" DATE,
    "notes" TEXT,
    "requestDate" DATE NOT NULL DEFAULT CURRENT_DATE,
    "status" VARCHAR(20) NOT NULL,
    "studentId" VARCHAR(20) NOT NULL,
    CONSTRAINT chk_req_dates CHECK ("moveOutDate" > "moveInDate"),
    CONSTRAINT fk_request_student FOREIGN KEY ("studentId") REFERENCES unistay."STUDENT" ("studentId")
);

-- 11. TENANCY AGREEMENT Table
CREATE TABLE unistay."TENANCY_AGREEMENT" (
    "leaseId" VARCHAR(20) PRIMARY KEY,
    "leaseNumber" VARCHAR(50) UNIQUE NOT NULL,
    "signedDate" DATE NOT NULL,
    "startDate" DATE NOT NULL,
    "endDate" DATE NOT NULL,
    "agreedRentAmount" NUMERIC(10,2) NOT NULL,
    "currency" VARCHAR(10) NOT NULL,
    "securityDepositAmount" NUMERIC(10,2) NOT NULL DEFAULT 0,
    "paymentTerms" VARCHAR(100),
    "status" VARCHAR(20) NOT NULL,
    "contractPdfUrl" VARCHAR(500),
    "allocationType" unistay."allocationType" NOT NULL,
    "unitId" VARCHAR(20),
    "roomId" VARCHAR(20),
    "studentId" VARCHAR(20) NOT NULL,
    "guarantorSsn" VARCHAR(20) NOT NULL,
    "staffId" VARCHAR(20) NOT NULL,
    CONSTRAINT fk_tenancy_unit FOREIGN KEY ("unitId") REFERENCES unistay."HOUSING_UNIT" ("unitId"),
    CONSTRAINT fk_tenancy_room FOREIGN KEY ("roomId") REFERENCES unistay."ROOM" ("roomId"),
    CONSTRAINT fk_tenancy_student FOREIGN KEY ("studentId") REFERENCES unistay."STUDENT" ("studentId"),
    CONSTRAINT fk_tenancy_guarantor FOREIGN KEY ("guarantorSsn") REFERENCES unistay."GUARANTOR" ("ssn"),
    CONSTRAINT fk_tenancy_staff FOREIGN KEY ("staffId") REFERENCES unistay."STAFF" ("staffId"),
    CONSTRAINT chk_lease_dates CHECK ("endDate" > "startDate"),
    CONSTRAINT chk_unit_or_room CHECK (
        ("unitId" IS NOT NULL AND "roomId" IS NULL) OR 
        ("unitId" IS NULL AND "roomId" IS NOT NULL)
    )
);

-- 12. PAYMENT TRANSACTION Table
CREATE TABLE unistay."PAYMENT_TRANSACTION" (
    "transactionId" VARCHAR(20) PRIMARY KEY,
    "receiptNumber" VARCHAR(50) UNIQUE NOT NULL,
    "amount" NUMERIC(10,2) NOT NULL CHECK ("amount" > 0),
    "currency" VARCHAR(10) NOT NULL,
    "paymentDate" TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "paymentMethod" VARCHAR(50) NOT NULL,
    "transactionType" VARCHAR(50) NOT NULL,
    "referenceNumber" VARCHAR(100),
    "status" VARCHAR(20) NOT NULL,
    "receiptPdfUrl" VARCHAR(500),
    "leaseId" VARCHAR(20),
    "agreementId" VARCHAR(20),
    "originalTransactionId" VARCHAR(20),
    "staffId" VARCHAR(20),
    CONSTRAINT fk_payment_lease FOREIGN KEY ("leaseId") REFERENCES unistay."TENANCY_AGREEMENT" ("leaseId"),
    CONSTRAINT fk_payment_agreement FOREIGN KEY ("agreementId") REFERENCES unistay."MANAGEMENT_AGREEMENT" ("agreementId"),
    CONSTRAINT fk_payment_original FOREIGN KEY ("originalTransactionId") REFERENCES unistay."PAYMENT_TRANSACTION" ("transactionId"),
    CONSTRAINT fk_payment_staff FOREIGN KEY ("staffId") REFERENCES unistay."STAFF" ("staffId"),
    CONSTRAINT chk_payment_target CHECK (
        ("leaseId" IS NOT NULL AND "agreementId" IS NULL) OR 
        ("leaseId" IS NULL AND "agreementId" IS NOT NULL)
    )
);

-- =========================================
-- INSERT SAMPLE DATA 
-- =========================================

INSERT INTO unistay."OWNER" ("ssn", "firstName", "midName", "lastName", "gender", "phone", "secondaryPhone", "email", "city", "area", "street", "landmark", "bankAccount") VALUES
('OWN100012345', 'Ahmad', 'Sami', 'Kamal', 'M', '0599123456', '0569123456', 'ahmad.kamal@email.com', 'Nablus', 'Rafidia', 'Main St', 'Near Arab Bank', 'PALBANK-123456789'),
('OWN100054321', 'Maha', 'Ali', 'Saed', 'F', '0599654321', NULL, 'maha.s@email.com', 'Nablus', 'Al-Makhfiya', 'Al-Quds St', 'Next to Pharmacy', 'ARABANK-987654321'),
('OWN100098765', 'Sami', 'Nader', 'Yassin', 'M', '0599112233', '092345678', 'sami.y@email.com', 'Nablus', 'Amman St', 'Commercial St', 'Opposite Mall', 'ISLBANK-112233445'),
('OWN100045678', 'Rula', 'Hasan', 'Nader', 'F', '0569334455', NULL, 'rula.n@email.com', 'Nablus', 'Sufian St', 'Market St', 'Near Post Office', 'PALBANK-334455667'),
('OWN100024680', 'Khaled', 'Mohammad', 'Omar', 'M', '0599556677', '0569556677', 'k.omar@email.com', 'Nablus', 'Al-Masakin', 'North St', 'Near School', 'ARABANK-556677889');

INSERT INTO unistay."BUILDING" ("buildingId", "buildingName", "city", "area", "street", "landmark", "nearestCampus", "studentCategory", "totalFloors", "hasFamilyAccommodation", "securityPhone", "hasElevator", "nearestGate", "distanceToCampusMeters", "imageUrl", "hasParking", "walkMinutesToCampus", "ownerSsn") VALUES
('BLD-001', 'Al-Najah Tower', 'Nablus', 'Al-Makhfiya', 'Main St', 'Near Bakery', 'Old Campus', 'Male', 5, FALSE, '092341111', TRUE, 'Main Gate', 150, 'url/img_bld001.jpg', TRUE, 2, 'OWN100012345'),
('BLD-002', 'Al-Yasmeen Residence', 'Nablus', 'Al-Juneid', 'Academy St', 'Next to Gym', 'New Campus', 'Female', 7, FALSE, '092342222', TRUE, 'Academy Gate', 300, 'url/img_bld002.jpg', FALSE, 4, 'OWN100054321'),
('BLD-003', 'Student Oasis', 'Nablus', 'Zawata', 'Tunis St', 'Near Supermarket', 'New Campus', 'Male', 4, TRUE, '092343333', FALSE, 'Medical Gate', 500, 'url/img_bld003.jpg', TRUE, 6, 'OWN100098765'),
('BLD-004', 'Rose Building', 'Nablus', 'Rafidia', 'Yafa St', 'Opposite Cafe', 'Old Campus', 'Female', 6, FALSE, '092344444', TRUE, 'Engineering Gate', 200, 'url/img_bld004.jpg', FALSE, 3, 'OWN100045678'),
('BLD-005', 'Campus View', 'Nablus', 'Al-Makhfiya', 'Bank St', 'Near Arab Bank', 'Old Campus', 'Male', 3, TRUE, NULL, FALSE, 'Main Gate', 800, 'url/img_bld005.jpg', TRUE, 10, 'OWN100024680');

INSERT INTO unistay."STAFF" ("staffId", "username", "passwordHash", "firstName", "midName", "lastName", "city", "area", "street", "landmark", "phone", "email", "position", "hireDate", "lastLoginDate", "status") VALUES
('STF-101', 'aya_n', md5('pass123'), 'Aya', 'Nidal', 'Sawalma', 'Nablus', 'Asira', 'Main St', 'Near Mosque', '0599101010', 'aya@unistay.ps', 'Manager', '2025-01-15', '2026-11-28 08:30:00', 'ACTIVE'),
('STF-102', 'shaima_r', md5('pass456'), 'Shaima', 'Raed', 'Mansour', 'Nablus', 'Rafidia', 'Amman St', 'Near Mall', '0599202020', 'shaima@unistay.ps', 'Admin', '2025-02-01', '2026-11-28 09:00:00', 'ACTIVE'),
('STF-103', 'tariq_m', md5('pass789'), 'Tariq', 'Ahmad', 'Mahmoud', 'Ramallah', 'Al-Masyoun', 'Ersal St', 'Near Bank', '0569303030', 'tariq@unistay.ps', 'Inspector', '2025-06-10', '2026-11-27 15:45:00', 'ACTIVE'),
('STF-104', 'huda_s', md5('passabc'), 'Huda', 'Sami', 'Saleem', 'Tulkarm', 'Center', 'Market St', 'Near Post Office', '0599404040', 'huda@unistay.ps', 'Agent', '2026-03-20', '2026-11-28 10:15:00', 'ACTIVE'),
('STF-105', 'rami_a', md5('passxyz'), 'Rami', 'Khaled', 'Ameer', 'Jenin', 'Camp', 'Haifa St', 'Near Hospital', '0569505050', 'rami@unistay.ps', 'Agent', '2026-08-01', NULL, 'ON_LEAVE');

INSERT INTO unistay."GUARANTOR" ("ssn", "firstName", "midName", "lastName", "phone", "jobTitle", "city", "area", "street", "landmark") VALUES
('GRN111222333', 'Nidal', 'Sami', 'Sawalma', '0598111222', 'Teacher', 'Nablus', 'Asira', 'Main St', 'Near School'),
('GRN444555666', 'Raed', 'Ahmad', 'Mansour', '0598444555', 'Engineer', 'Nablus', 'Rafidia', 'Amman St', 'Near Clinic'),
('GRN777888999', 'Saleh', 'Mahmoud', 'Jawad', '0568777888', 'Merchant', 'Tulkarm', 'Center', 'Market St', 'Near Mosque'),
('GRN222333444', 'Khawla', 'Hasan', 'Ahmad', '0598222333', 'Nurse', 'Qalqilya', 'North', 'Hospital St', 'Near Hospital'),
('GRN555666777', 'Mounir', 'Kamal', 'Fares', '0568555666', 'Doctor', 'Jenin', 'Center', 'Haifa St', 'Near Pharmacy');

INSERT INTO unistay."STUDENT" ("studentId", "ssn", "firstName", "midName", "lastName", "gender", "major", "academicYear", "campus", "city", "area", "street", "landmark", "phone", "email", "status", "guarantorSsn", "guarantorRelationship") VALUES
('STU-2023001', 'STD11111', 'Omar', 'Nidal', 'Sawalma', 'M', 'Computer Engineering', 4, 'New Campus', 'Nablus', 'Asira', 'Main St', 'Near School', '0597111111', 'omar@stu.edu.ps', 'REGISTERED', 'GRN111222333', 'Son'),
('STU-2024002', 'STD22222', 'Leen', 'Raed', 'Mansour', 'F', 'Medicine', 3, 'New Campus', 'Nablus', 'Rafidia', 'Amman St', 'Near Clinic', '0567222222', 'leen@stu.edu.ps', 'REGISTERED', 'GRN444555666', 'Daughter'),
('STU-2025003', 'STD33333', 'Ahmad', 'Saleh', 'Jawad', 'M', 'Law', 2, 'Old Campus', 'Tulkarm', 'Center', 'Market St', 'Near Mosque', '0597333333', 'ahmad@stu.edu.ps', 'LOOKING', 'GRN777888999', 'Son'),
('STU-2026004', 'STD44444', 'Sara', 'Fawzi', 'Ahmad', 'F', 'IT', 1, 'Old Campus', 'Qalqilya', 'North', 'Hospital St', 'Near Hospital', '0567444444', 'sara@stu.edu.ps', 'LOOKING', 'GRN222333444', 'Niece'),
('STU-2023005', 'STD55555', 'Yazan', 'Mounir', 'Fares', 'M', 'Accounting', 4, 'Old Campus', 'Jenin', 'Center', 'Haifa St', 'Near Pharmacy', '0597555555', 'yazan@stu.edu.ps', 'REGISTERED', 'GRN555666777', 'Son');

INSERT INTO unistay."MANAGEMENT_AGREEMENT" ("agreementId", "agreementNumber", "startDate", "endDate", "commissionPercentage", "payoutTerms", "status", "autoRenewal", "contractPdfUrl", "termsAndConditions", "ownerSsn") VALUES
('MGT-1001', 'MA-2025-01', '2025-01-01', '2028-01-01', 10.00, 'Monthly Bank Transfer', 'ACTIVE', TRUE, 'url/ma_1001.pdf', 'Standard terms apply', 'OWN100012345'),
('MGT-1002', 'MA-2025-02', '2025-06-01', '2027-06-01', 12.50, 'Quarterly Cheque', 'ACTIVE', FALSE, 'url/ma_1002.pdf', 'Include cleaning fee', 'OWN100054321'),
('MGT-1003', 'MA-2026-03', '2026-01-01', '2027-01-01', 8.00, 'Monthly Cash', 'ACTIVE', TRUE, 'url/ma_1003.pdf', 'No pets allowed strict', 'OWN100098765'),
('MGT-1004', 'MA-2024-04', '2024-09-01', '2026-09-01', 15.00, 'Bi-annual Bank Transfer', 'ACTIVE', FALSE, 'url/ma_1004.pdf', 'Maintenance by owner', 'OWN100045678'),
('MGT-1005', 'MA-2023-05', '2023-01-01', '2025-01-01', 10.00, 'Monthly Cheque', 'EXPIRED', FALSE, 'url/ma_1005.pdf', 'Old contract', 'OWN100024680');

INSERT INTO unistay."HOUSING_UNIT" ("unitId", "unitNumber", "floor", "unitType", "areaSqm", "roomCount", "bathroomCount", "approvedTotalCapacity", "rentalBasis", "rentAmount", "currency", "paymentPeriod", "waterMeterNo", "electricityMeterNo", "waterTankCount", "hasInternet", "internetSubscriptionNo", "internetSpeed", "hasGeneralBalcony", "isAvailable", "approvalStatus", "imageUrl", "readinessStatus", "allowsSmoking", "allowsPets", "buildingId", "agreementId") VALUES
('UNT-501', 'A1', 1, 'Apartment', 120.00, 3, 2, 6, 'PLACE', 600.00, 'ILS', 'Monthly', 'W-1001', 'E-2001', 2, TRUE, 'NET-3001', '30 Mbps', TRUE, TRUE, 'APPROVED', 'url/u501.jpg', 'READY', FALSE, FALSE, 'BLD-001', 'MGT-1001'),
('UNT-502', 'B2', 2, 'Studio', 45.00, 1, 1, 2, 'UNIT', 1200.00, 'ILS', 'Monthly', 'W-1002', 'E-2002', 1, TRUE, 'NET-3002', '50 Mbps', FALSE, FALSE, 'APPROVED', 'url/u502.jpg', 'RENTED', FALSE, FALSE, 'BLD-002', 'MGT-1002'),
('UNT-503', 'A2', 1, 'Apartment', 100.00, 2, 1, 4, 'ROOM', 800.00, 'ILS', 'Monthly', 'W-1003', 'E-2003', 1, FALSE, NULL, NULL, TRUE, TRUE, 'APPROVED', 'url/u503.jpg', 'READY', TRUE, FALSE, 'BLD-003', 'MGT-1003'),
('UNT-504', 'C4', 4, 'Studio', 50.00, 1, 1, 1, 'UNIT', 150.00, 'JOD', 'Monthly', 'W-1004', 'E-2004', 1, TRUE, 'NET-3004', '100 Mbps', TRUE, TRUE, 'APPROVED', 'url/u504.jpg', 'READY', FALSE, TRUE, 'BLD-004', 'MGT-1004'),
('UNT-505', 'A3', 3, 'Apartment', 130.00, 3, 2, 5, 'FLEXIBLE', 500.00, 'ILS', 'Monthly', 'W-1005', 'E-2005', 2, TRUE, 'NET-3005', '30 Mbps', TRUE, FALSE, 'PENDING_REPAIR', 'url/u505.jpg', 'MAINTENANCE', FALSE, FALSE, 'BLD-001', 'MGT-1001');

INSERT INTO unistay."ROOM" ("roomId", "roomNumber", "approvedCapacity", "currentOccupants", "areaSqm", "hasPrivateBathroom", "hasPrivateBalcony", "viewType", "imageUrl", "isAvailable", "readinessStatus", "placeRent", "unitId") VALUES
('RM-601', 'R1', 2, 1, 20.00, TRUE, FALSE, 'Street View', 'url/r601.jpg', TRUE, 'READY', 300.00, 'UNT-501'),
('RM-602', 'R2', 2, 2, 22.00, FALSE, TRUE, 'Mountain View', 'url/r602.jpg', FALSE, 'RENTED', 300.00, 'UNT-501'),
('RM-603', 'Studio-1', 2, 2, 35.00, TRUE, FALSE, 'City View', 'url/r603.jpg', FALSE, 'RENTED', NULL, 'UNT-502'),
('RM-604', 'R1', 2, 0, 18.00, FALSE, FALSE, 'Internal View', 'url/r604.jpg', TRUE, 'READY', 400.00, 'UNT-503'),
('RM-605', 'Studio-C4', 1, 0, 40.00, TRUE, TRUE, 'Campus View', 'url/r605.jpg', TRUE, 'READY', NULL, 'UNT-504');

INSERT INTO unistay."FACILITY_AND_CONDITION" ("facilityId", "title", "category", "quantity", "itemCondition", "isMandatoryRule", "violationPenalty", "description", "unitId", "staffId") VALUES
('FAC-701', 'Single Bed', 'Furniture', 6, 'Good', FALSE, 100.00, 'Wooden frame single bed', 'UNT-501', 'STF-103'),
('FAC-702', 'Study Desk', 'Furniture', 2, 'New', FALSE, 50.00, 'Desk with chair', 'UNT-502', 'STF-103'),
('FAC-703', 'Refrigerator', 'Appliance', 1, 'Fair', FALSE, 300.00, 'LG fridge', 'UNT-503', 'STF-103'),
('FAC-704', 'No loud noise after 10 PM', 'Rule', 1, 'N/A', TRUE, 50.00, 'Building policy', 'UNT-504', 'STF-102'),
('FAC-705', 'Washing Machine', 'Appliance', 1, 'Needs Repair', FALSE, 250.00, 'Samsung 7kg', 'UNT-505', 'STF-103');

INSERT INTO unistay."HOUSING_REQUEST" ("requestId", "preferredCampus", "preferredArea", "maxWalkMinutes", "preferredRentalBasis", "preferredRoomType", "maxBudget", "currency", "paymentPeriod", "requiresElevator", "requiresParking", "allowsSmoking", "allowsPets", "preferredRoommateMajor", "moveInDate", "moveOutDate", "notes", "status", "studentId") VALUES
('REQ-801', 'New Campus', 'Al-Juneid', 10, 'PLACE', 'Shared', 350.00, 'ILS', 'Monthly', TRUE, FALSE, FALSE, FALSE, 'Computer Engineering', '2026-09-01', '2027-06-30', 'Quiet roommate preferred', 'FULFILLED', 'STU-2023001'),
('REQ-802', 'New Campus', 'Zawata', 15, 'UNIT', 'Studio', 1500.00, 'ILS', 'Monthly', TRUE, TRUE, FALSE, FALSE, NULL, '2026-09-01', '2027-08-31', 'Need fast internet', 'FULFILLED', 'STU-2024002'),
('REQ-803', 'Old Campus', 'Al-Makhfiya', 5, 'ROOM', 'Single', 850.00, 'ILS', 'Monthly', FALSE, FALSE, TRUE, FALSE, NULL, '2026-09-15', '2027-06-15', 'Ground floor preferred', 'SEARCHING', 'STU-2025003'),
('REQ-804', 'Old Campus', 'Rafidia', 20, 'UNIT', 'Studio', 200.00, 'JOD', 'Monthly', TRUE, FALSE, FALSE, TRUE, NULL, '2026-10-01', '2027-06-30', 'Must allow cats', 'SEARCHING', 'STU-2026004'),
('REQ-805', 'Old Campus', 'Al-Makhfiya', 10, 'PLACE', 'Shared', 300.00, 'ILS', 'Monthly', FALSE, FALSE, FALSE, FALSE, 'Accounting', '2026-09-01', '2027-06-30', 'Morning person', 'FULFILLED', 'STU-2023005');

INSERT INTO unistay."TENANCY_AGREEMENT" ("leaseId", "leaseNumber", "signedDate", "startDate", "endDate", "agreedRentAmount", "currency", "securityDepositAmount", "paymentTerms", "status", "contractPdfUrl", "allocationType", "unitId", "roomId", "studentId", "guarantorSsn", "staffId") VALUES
('LSE-901', 'L-2026-001', '2026-08-20', '2026-09-01', '2027-06-30', 300.00, 'ILS', 300.00, 'Monthly Cash', 'ACTIVE', 'url/lease_901.pdf', 'PLACE', NULL, 'RM-601', 'STU-2023001', 'GRN111222333', 'STF-104'),
('LSE-902', 'L-2026-002', '2026-08-25', '2026-09-01', '2027-08-31', 1200.00, 'ILS', 1200.00, 'Monthly Bank Transfer', 'ACTIVE', 'url/lease_902.pdf', 'UNIT', 'UNT-502', NULL, 'STU-2024002', 'GRN444555666', 'STF-104'),
('LSE-903', 'L-2026-003', '2026-08-28', '2026-09-01', '2027-06-30', 300.00, 'ILS', 300.00, 'Monthly Cash', 'ACTIVE', 'url/lease_903.pdf', 'PLACE', NULL, 'RM-602', 'STU-2023005', 'GRN555666777', 'STF-105'),
('LSE-904', 'L-2026-004', '2026-08-29', '2026-09-01', '2027-06-30', 300.00, 'ILS', 300.00, 'Monthly Cash', 'ACTIVE', 'url/lease_904.pdf', 'PLACE', NULL, 'RM-602', 'STU-2025003', 'GRN777888999', 'STF-105'),
('LSE-905', 'L-2025-101', '2025-08-15', '2025-09-01', '2026-06-30', 800.00, 'ILS', 800.00, 'Bi-annual Cheque', 'COMPLETED', 'url/lease_905.pdf', 'ROOM', NULL, 'RM-604', 'STU-2026004', 'GRN222333444', 'STF-102');

INSERT INTO unistay."PAYMENT_TRANSACTION" ("transactionId", "receiptNumber", "amount", "currency", "paymentMethod", "transactionType", "referenceNumber", "status", "receiptPdfUrl", "leaseId", "agreementId", "originalTransactionId", "staffId") VALUES
('TRX-1001', 'RCP-2026-001', 300.00, 'ILS', 'Cash', 'Rent Receipt', NULL, 'COMPLETED', 'url/rcp_1001.pdf', 'LSE-901', NULL, NULL, 'STF-101'),
('TRX-1002', 'RCP-2026-002', 1200.00, 'ILS', 'Bank Transfer', 'Rent Receipt', 'REF-998877', 'COMPLETED', 'url/rcp_1002.pdf', 'LSE-902', NULL, NULL, 'STF-102'),
('TRX-1003', 'RCP-2026-003', 270.00, 'ILS', 'Bank Transfer', 'Owner Payout', 'TRF-112233', 'COMPLETED', 'url/rcp_1003.pdf', NULL, 'MGT-1001', NULL, 'STF-101'),
('TRX-1004', 'RCP-2026-004', 1200.00, 'ILS', 'Bank Transfer', 'Rent Receipt', 'REF-998888', 'PENDING', 'url/rcp_1004.pdf', 'LSE-902', NULL, NULL, NULL),
('TRX-1005', 'RCP-2026-005', 300.00, 'ILS', 'Cash', 'Security Deposit', NULL, 'COMPLETED', 'url/rcp_1005.pdf', 'LSE-901', NULL, NULL, 'STF-104'),
('TRX-1006', 'RCP-2026-006', 50.00, 'ILS', 'Cash', 'Refund', NULL, 'COMPLETED', 'url/rcp_1006.pdf', 'LSE-901', NULL, 'TRX-1005', 'STF-101');

-- =========================================
-- 3. Triggers & Functions (PL/pgSQL)
-- =========================================

-- Trigger Function: Update room currentOccupants after new TENANCY_AGREEMENT
CREATE OR REPLACE FUNCTION unistay.update_room_occupants()
RETURNS TRIGGER 
LANGUAGE PLPGSQL
AS $$
BEGIN
    IF NEW."roomId" IS NOT NULL AND NEW."status" = 'ACTIVE' THEN
        UPDATE unistay."ROOM"
        SET "currentOccupants" = "currentOccupants" + 1
        WHERE "roomId" = NEW."roomId";
    END IF;
    RETURN NEW;
END;
$$;

-- Binding the Trigger to TENANCY_AGREEMENT
CREATE TRIGGER trg_after_lease_insert
AFTER INSERT ON unistay."TENANCY_AGREEMENT"
FOR EACH ROW
EXECUTE PROCEDURE unistay.update_room_occupants();