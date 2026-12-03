package dev.diona.linux.desktop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
class DesktopEntryParserTest{@Test fun localized(){val e=DesktopEntryParser.parse("[Desktop Entry]\nType=Application\nName=Default\nName[ru]=Приложение\nExec=/usr/bin/demo %U\nCategories=Utility;Development;\n","ru_RU.UTF-8");assertEquals("Приложение",e.name);assertEquals(listOf("Utility","Development"),e.categories)}@Test fun hiddenRejected(){assertFailsWith<DesktopEntryException>{DesktopEntryParser.parse("[Desktop Entry]\nType=Application\nName=Hidden\nExec=hidden\nNoDisplay=true")}}}
