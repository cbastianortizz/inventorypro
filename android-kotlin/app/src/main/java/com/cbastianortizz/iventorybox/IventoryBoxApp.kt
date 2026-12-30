package com.cbastianortizz.iventorybox

import android.app.Application
import com.cbastianortizz.iventorybox.data.InventoryRepository
import com.cbastianortizz.iventorybox.data.IventoryDatabase

class IventoryBoxApp : Application() {
    val database: IventoryDatabase by lazy { IventoryDatabase.getInstance(this) }
    val repository: InventoryRepository by lazy { InventoryRepository(database, filesDir) }
}
