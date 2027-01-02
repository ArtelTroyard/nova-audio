package io.github.arteltroyard.novaaudio.core

import com.google.gson.Gson
import com.google.gson.JsonObject

/** Every text the server sends to players. The English text is in `lang/server/en.json`. */
enum class Message(val key: String) {
    HELP("help"),
    PLAYERS_ONLY("playersOnly"),
    NO_PERMISSION("noPermission"),
    FIRST_POINT("firstPointSelected"),
    SECOND_POINT("secondPointSelected"),
    OFFER("offer"),
    OFFER_CHOICE("offerChoice"),
    OFFER_MORE("offerMore"),
    OFFER_HINT("offerHint"),
    OFFER_FULL("offerFull"),
    NO_DISPLAY_NEAR("noDisplayNear"),
    DISPLAY_AT("displayAt"),
    DISPLAY_OF("displayOf"),
    DISPLAY_OF_OTHER("displayOfOther"),
    SELECTION_CLEARED("selectionCleared"),
    NO_SELECTION("noSelection"),
    WRONG_SHAPE("wrongShape"),
    WRONG_MATERIAL("wrongMaterial"),
    MATERIAL_CONFLICT("materialConflict"),
    OVERLAP("overlap"),
    DISPLAY_NOT_CONNECTED("displayNotConnected"),
    DISPLAY_NEEDED("displayNeeded"),
    NO_DISPLAY("noDisplay"),
    DISPLAY_NOT_ALLOWED("displayNotAllowed"),
    DISPLAY_LINKED("displayLinked"),
    TOO_FAR("tooFar"),
    SIDE_TAKEN("sideTaken"),
    SIDE_TAKEN_UNLINKED("sideTakenUnlinked"),
    CREATED("created"),
    CREATED_REAR("createdRear"),
    CREATED_UNLINKED("createdUnlinked"),
    NO_SPEAKER("noSpeaker"),
    SPEAKER_NOT_ALLOWED("speakerNotAllowed"),
    DELETED("deleted"),
    NO_SPEAKERS("noSpeakers"),
    UNLINKED("unlinked"),
    PROTECTED("speakerProtected"),
    INFO("info"),
    INFO_NO_DISPLAY("infoNoDisplay"),
    LIST_EMPTY("listEmpty"),
    LIST_HEADER("listHeader"),
    LIST_ENTRY("listEntry"),
    RELOADED("reloaded"),
    RELOAD_FAILED("reloadFailed"),
    NOT_RUNNING("notRunning"),
    SIDE_LEFT("sideLeft"),
    SIDE_RIGHT("sideRight"),
    SIDE_REAR_LEFT("sideRearLeft"),
    SIDE_REAR_RIGHT("sideRearRight"),
    CHANNEL_LEFT("channelLeft"),
    CHANNEL_RIGHT("channelRight"),
    CHANNEL_REAR_LEFT("channelRearLeft"),
    CHANNEL_REAR_RIGHT("channelRearRight"),
    CHANNEL_BOTH("channelBoth"),
}

/** The message texts, with `{0}`, `{1}` and so on as placeholders. */
class Messages private constructor(private val texts: Map<Message, String>) {
    fun format(message: Message, vararg args: Any): String =
        PLACEHOLDER.replace(texts.getValue(message)) { match ->
            args.getOrNull(match.groupValues[1].toInt())?.toString() ?: match.value
        }

    companion object {
        private val PLACEHOLDER = Regex("\\{(\\d)}")
        private const val ENGLISH = "/assets/novaaudio/lang/server/en.json"

        fun bundled(): Messages {
            val stream = checkNotNull(Messages::class.java.getResourceAsStream(ENGLISH)) { "$ENGLISH is missing." }
            val json = stream.reader(Charsets.UTF_8).use { Gson().fromJson(it, JsonObject::class.java) }
            return Messages(Message.entries.associateWith { json.get(it.key)?.asString ?: error("No text for ${it.key}.") })
        }
    }
}
