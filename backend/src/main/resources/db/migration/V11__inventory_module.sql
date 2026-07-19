-- Phase 11: Inventory module
-- Suppliers, warehouses, item master, append-only stock ledger, purchase orders and transfers.

CREATE TABLE suppliers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    hospital_id UUID NOT NULL REFERENCES hospitals(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    contact_person VARCHAR(255),
    phone VARCHAR(50),
    email VARCHAR(255),
    address VARCHAR(500),
    gst_number VARCHAR(50),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (hospital_id, code)
);

CREATE TABLE warehouses (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    hospital_id UUID NOT NULL REFERENCES hospitals(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    location VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (hospital_id, code)
);

CREATE TABLE inventory_items (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    hospital_id UUID NOT NULL REFERENCES hospitals(id) ON DELETE CASCADE,
    preferred_supplier_id UUID REFERENCES suppliers(id) ON DELETE SET NULL,
    item_code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(500),
    category VARCHAR(50) NOT NULL,
    unit_of_measure VARCHAR(50) NOT NULL,
    reorder_level INTEGER NOT NULL DEFAULT 0,
    unit_cost NUMERIC(12,2) NOT NULL DEFAULT 0,
    batch_tracked BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (hospital_id, item_code),
    CONSTRAINT chk_inventory_items_reorder_level CHECK (reorder_level >= 0),
    CONSTRAINT chk_inventory_items_unit_cost CHECK (unit_cost >= 0)
);

CREATE TABLE purchase_orders (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    hospital_id UUID NOT NULL REFERENCES hospitals(id) ON DELETE CASCADE,
    supplier_id UUID NOT NULL REFERENCES suppliers(id),
    warehouse_id UUID NOT NULL REFERENCES warehouses(id),
    order_number VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    order_date DATE NOT NULL,
    expected_delivery_date DATE,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    notes VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE purchase_order_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES inventory_items(id),
    quantity_ordered INTEGER NOT NULL,
    quantity_received INTEGER NOT NULL DEFAULT 0,
    unit_price NUMERIC(12,2) NOT NULL DEFAULT 0,
    line_total NUMERIC(14,2) NOT NULL DEFAULT 0,
    CONSTRAINT chk_po_lines_quantity_ordered CHECK (quantity_ordered > 0),
    CONSTRAINT chk_po_lines_quantity_received CHECK (quantity_received >= 0 AND quantity_received <= quantity_ordered)
);

CREATE TABLE stock_transfers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    item_id UUID NOT NULL REFERENCES inventory_items(id),
    source_warehouse_id UUID NOT NULL REFERENCES warehouses(id),
    destination_warehouse_id UUID NOT NULL REFERENCES warehouses(id),
    transfer_number VARCHAR(100) NOT NULL UNIQUE,
    quantity INTEGER NOT NULL,
    reason VARCHAR(500),
    transferred_by VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_stock_transfers_quantity CHECK (quantity > 0),
    CONSTRAINT chk_stock_transfers_distinct_warehouses CHECK (source_warehouse_id <> destination_warehouse_id)
);

-- Append-only ledger. Balances are derived as SUM(quantity_delta); rows are never updated.
CREATE TABLE stock_ledger_entries (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    item_id UUID NOT NULL REFERENCES inventory_items(id),
    warehouse_id UUID NOT NULL REFERENCES warehouses(id),
    movement_type VARCHAR(50) NOT NULL,
    quantity_delta INTEGER NOT NULL,
    unit_cost NUMERIC(12,2),
    batch_number VARCHAR(100),
    expiry_date DATE,
    reference_type VARCHAR(50),
    reference_id UUID,
    notes VARCHAR(500),
    performed_by VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_stock_ledger_non_zero CHECK (quantity_delta <> 0)
);

CREATE INDEX idx_suppliers_hospital ON suppliers(hospital_id);
CREATE INDEX idx_warehouses_hospital ON warehouses(hospital_id);
CREATE INDEX idx_inventory_items_hospital ON inventory_items(hospital_id);
CREATE INDEX idx_inventory_items_category ON inventory_items(category);
CREATE INDEX idx_purchase_orders_hospital ON purchase_orders(hospital_id);
CREATE INDEX idx_purchase_orders_supplier ON purchase_orders(supplier_id);
CREATE INDEX idx_purchase_orders_status ON purchase_orders(status);
CREATE INDEX idx_purchase_order_lines_order ON purchase_order_lines(purchase_order_id);
CREATE INDEX idx_stock_transfers_item ON stock_transfers(item_id);

-- Balance lookups always filter on item + warehouse, so lead the index with that pair.
CREATE INDEX idx_stock_ledger_item_warehouse ON stock_ledger_entries(item_id, warehouse_id);
CREATE INDEX idx_stock_ledger_created_at ON stock_ledger_entries(created_at);
CREATE INDEX idx_stock_ledger_reference ON stock_ledger_entries(reference_type, reference_id);
