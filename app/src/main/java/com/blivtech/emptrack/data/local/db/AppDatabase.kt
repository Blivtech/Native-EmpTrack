package com.blivtech.emptrack.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.blivtech.emptrack.data.local.EntryWorkEntity
import com.blivtech.emptrack.data.local.ProductEntryEntity
import com.blivtech.emptrack.data.local.dao.*
import com.blivtech.emptrack.data.local.entity.*

@Database(
    entities = [
        CompanyEntity::class,
        ShiftEntity::class,
        DepartmentEntity::class,
        DesignationEntity::class,
        ShiftPlanEntity::class,
        EmployeeEntity::class,
        ContractProductEntity::class,
        UnitEntity::class,
        ContractEntryEntity::class,
        ProductWorkEntity::class,
        WorkEntryEntity::class,
        ProductEntity::class,
        ProcessEntity::class,
        ProductEntryEntity::class,
        EntryWorkEntity::class

    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun companyDao(): CompanyDao
    abstract fun shiftDao(): ShiftDao
    abstract fun departmentDao(): DepartmentDao
    abstract fun designationDao(): DesignationDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun shiftPlanDao(): ShiftPlanDao
    abstract fun contractProductDao(): ContractProductDao
    abstract fun unitDao(): UnitDao
    abstract fun contractEntryDao(): ContractEntryDao
    abstract fun productDao(): ProductDao
    abstract fun workEntryDao(): WorkEntryDao
    abstract fun entryDao(): EntryDao


}