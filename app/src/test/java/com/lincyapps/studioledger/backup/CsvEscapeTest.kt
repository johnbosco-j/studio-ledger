package com.lincyapps.studioledger.backup

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvEscapeTest {
    private fun c(v: Any?) = BackupManager.csv(v)

    @Test fun plain() = assertEquals("Lincy", c("Lincy"))
    @Test fun nullIsEmpty() = assertEquals("", c(null))
    @Test fun comma() = assertEquals("\"Anna Nagar, Chennai\"", c("Anna Nagar, Chennai"))
    @Test fun quotes() = assertEquals("\"She said \"\"wow\"\"\"", c("She said \"wow\""))
    @Test fun newline() = assertEquals("\"line1\nline2\"", c("line1\nline2"))
    @Test fun tamil() = assertEquals("லின்சி", c("லின்சி"))
    @Test fun negativeAmountStaysNumber() = assertEquals("-500.00", c("-500.00"))
    @Test fun formulaDefused() = assertEquals("\"'=HYPERLINK(1)\"", c("=HYPERLINK(1)"))
    @Test fun dashTextDefused() = assertEquals("\"'-cmd\"", c("-cmd"))
}
