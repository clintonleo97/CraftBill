package com.craftbill.invoice

import android.app.Application
import com.craftbill.invoice.billing.BillingManager
import com.craftbill.invoice.data.CraftBillDatabase
import com.craftbill.invoice.data.CraftBillRepository

class CraftBillApp : Application() {
    val database by lazy { CraftBillDatabase.getInstance(this) }
    val repository by lazy { CraftBillRepository(database.dao()) }
    val billingManager by lazy { BillingManager(this) }
}
