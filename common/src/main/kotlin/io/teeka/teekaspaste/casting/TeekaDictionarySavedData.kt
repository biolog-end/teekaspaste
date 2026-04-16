package io.teeka.teekaspaste.casting

import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.saveddata.SavedData
import java.util.UUID

class TeekaDictionarySavedData : SavedData() {
    private val dictionaries: MutableMap<UUID, MutableMap<String, String>> = mutableMapOf()

    override fun save(tag: CompoundTag): CompoundTag {
        val list = ListTag()
        for ((uuid, dict) in dictionaries) {
            val pTag = CompoundTag()
            pTag.putUUID("player", uuid)
            val dTag = CompoundTag()
            for ((name, code) in dict) {
                dTag.putString(name, code)
            }
            pTag.put("dict", dTag)
            list.add(pTag)
        }
        tag.put("players", list)
        return tag
    }

    fun addSpell(player: UUID, name: String, code: String) {
        val dict = dictionaries.getOrPut(player) { mutableMapOf() }
        dict[name] = code
        setDirty()
    }

    fun removeSpell(player: UUID, name: String) {
        dictionaries[player]?.remove(name)
        setDirty()
    }

    fun getSpell(player: UUID, name: String): String? {
        return dictionaries[player]?.get(name)
    }

    companion object {
        fun load(tag: CompoundTag): TeekaDictionarySavedData {
            val data = TeekaDictionarySavedData()
            val list = tag.getList("players", Tag.TAG_COMPOUND.toInt())
            for (i in 0 until list.size) {
                val pTag = list.getCompound(i)
                val uuid = pTag.getUUID("player")
                val dTag = pTag.getCompound("dict")
                val dict = mutableMapOf<String, String>()
                for (key in dTag.allKeys) {
                    dict[key] = dTag.getString(key)
                }
                data.dictionaries[uuid] = dict
            }
            return data
        }

        fun get(level: ServerLevel): TeekaDictionarySavedData {
            val storage = level.server.overworld().dataStorage
            return storage.computeIfAbsent(
                ::load,
                ::TeekaDictionarySavedData,
                "teekaspaste_dictionary"
            )
        }
    }
}
