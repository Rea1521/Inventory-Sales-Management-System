Inventory & Sales Management System
Overview
A comprehensive Java-based desktop application designed for small to medium businesses to manage inventory, track sales, process purchases, and generate business insights. The system provides an intuitive graphical user interface built with JavaFX and leverages PostgreSQL for robust data persistence.

Features
Core Modules
Dashboard
Real-time overview of key business metrics

Total revenue display with trend indicators

Sales count and performance metrics

Product inventory summary

Low stock alerts and notifications

Recent sales activity feed

Interactive sales chart visualization

Product Management
Complete CRUD operations for products

Stock level tracking and management

Low stock threshold configuration

Product categorization and filtering

SKU-based product identification

Supplier assignment for each product

Search and filter capabilities

Export product data to CSV and PDF formats

Sales Processing
Intuitive shopping cart interface

Real-time stock availability checking

Customer information capture

Multiple payment method options

Automatic invoice number generation

Sales history viewing and searching

Date-based sales filtering

Print invoice functionality

Export sales data to CSV

VAT calculation (15% South African rate)

Purchase Management
Create and manage purchase orders

Supplier selection and management

Purchase order numbering system

Expected delivery date tracking

Multiple status options (Pending, Received, Cancelled)

Payment status tracking

Purchase item line management

Automatic VAT calculation

Search and filter purchase orders

Stock receipt functionality

Supplier Management
Comprehensive supplier information storage

Contact person details and communication info

VAT number capture for South African suppliers

Payment terms configuration

Address and location management

Supplier search functionality

View products by supplier

Complete CRUD operations

Customer Management
Customer profile creation and management

Loyalty points tracking system

Customer type classification (Retail, Wholesale, Trade)

South African ID number capture

Contact information management

Address and location details

Purchase history tracking

Search and filter capabilities

Reporting & Analytics
Multiple report types:

Sales Reports with date range selection

Inventory Reports with valuation

Profit & Loss statements

Low Stock Reports

Category Analysis with pie charts

Supplier Reports

Interactive charts and graphs

Quick date filters (Today, This Week, This Month, Last Month, This Year)

Export to PDF and CSV formats

Summary cards with key metrics

Top products analysis

Expiring batches tracking

Inventory value calculations

Application Settings
Database connection configuration

Inventory valuation method selection (FIFO, LIFO, Average Cost)

Low stock threshold configuration

Expiry warning days setting

Report export path configuration

UI theme selection

Date format customization

Rows per page configuration

Automated backup settings

Manual backup and restore functionality

Settings export and import

Technology Stack
Backend
Java 17: Core programming language

PostgreSQL: Relational database management system

JDBC: Database connectivity and operations

Frontend
JavaFX: Modern UI framework

FXML: XML-based UI markup

CSS: Custom styling and theming

Build Tools
Maven: Project management and build automation

PostgreSQL JDBC Driver: Database connectivity

Libraries
iText 7: PDF generation for reports and invoices

ControlsFX: Enhanced UI components

SLF4J: Logging framework

System Architecture
The application follows the Model-View-Controller (MVC) architectural pattern:

Model Layer: Entity classes representing database tables

DAO Layer: Data access objects for database operations

Service Layer: Business logic and calculations

Controller Layer: UI event handling and view coordination

View Layer: FXML files defining user interface

Database Schema
The system uses PostgreSQL with the following main tables:

suppliers: Supplier information and contact details

products: Product inventory and pricing

warehouses: Warehouse location and management

inventory_batches: Batch-level inventory tracking with expiry

purchases: Purchase order headers

purchase_items: Purchase order line items

sales: Sales transaction headers

sale_items: Sales line items

customers: Customer information and loyalty data

Installation and Setup
Prerequisites
Java Development Kit (JDK) 17 or higher

PostgreSQL 12 or higher

Maven 3.6 or higher


Usage Guide
Navigation
The dashboard provides quick access to all modules via navigation cards

Each module has a consistent layout with toolbar, data table, and input form

Back buttons are available on all pages to return to the dashboard

Processing a Sale
Navigate to the Sales module

Select products and quantities to add to cart

Enter customer information

Select payment method

Click "Process Sale" to complete transaction

Optionally generate and save invoice as PDF

Managing Products
Navigate to Products module

Use toolbar buttons to Add, Edit, or Delete products

Search products using the search field

Filter by category or stock status

Click on a product row to edit its details

Export product list to CSV or PDF

Generating Reports
Navigate to Reports module

Select report type from dropdown

Choose date range or use quick filters

Click "Generate Report" to view results

Export to PDF or CSV as needed

Configuring Settings
Navigate to Settings module

Configure database connection parameters

Set inventory valuation method and thresholds

Configure backup settings and intervals

Customize UI preferences

Save settings to persist configuration  


Backup and Recovery
The system supports:

Manual database backups with timestamped files

Automated backups at configurable intervals

Backup retention policy configuration

Restore from previous backup files

Settings export and import for configuration backup

Troubleshooting
Common Issues
Database Connection Failure

Verify PostgreSQL service is running

Check database credentials in application.properties

Ensure database exists and is accessible

Application Won't Start

Verify Java 17 is installed and in PATH

Check that all Maven dependencies are downloaded

Review logs in the logs directory

PDF Generation Fails

Ensure write permissions in report directory

Check available disk space

Verify iText library is included in dependencies

Getting Help
For technical support or questions:

Review the logs in the logs directory

Check database connection status in Settings

Verify all required tables exist in database

License
This project is licensed under the MIT License. See the LICENSE file for details.

Acknowledgments
JavaFX community for documentation and examples

PostgreSQL team for the robust database system

Open source libraries used in this project

Version History
1.0.0: Initial release with complete CRUD operations, reporting, and inventory management