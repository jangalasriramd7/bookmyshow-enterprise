package com.bms.catalog;
class CatalogNotFoundException extends RuntimeException {
    CatalogNotFoundException(String message) { super(message); }
}
