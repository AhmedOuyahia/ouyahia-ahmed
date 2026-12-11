package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.DocumentExporter
import com.example.core.QrCodeGenerator
import com.example.core.stringsFor
import com.example.data.model.AppModule
import com.example.data.model.CustomRole
import com.example.data.model.DocumentRecord
import com.example.data.model.InvoiceCalculator
import com.example.data.model.Organization
import com.example.data.model.RbacAction
import com.example.data.model.RbacPolicy
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RaedEnterpriseTests {

    @Test
    fun `invoice calculator computes discount, 19 percent tax, partial and paid status accurately`() {
        val partial = InvoiceCalculator.calculate(
            subtotal = 10_000.0,
            discountAmount = 1_000.0,
            taxRatePercent = 19.0,
            paidAmount = 5_000.0
        )
        assertEquals(9_000.0, partial.taxableBase, 0.01)
        assertEquals(1_710.0, partial.taxAmount, 0.01)
        assertEquals(10_710.0, partial.totalAmount, 0.01)
        assertEquals(5_710.0, partial.remainingAmount, 0.01)
        assertEquals("PARTIAL", partial.computedStatus)

        val paid = InvoiceCalculator.calculate(
            subtotal = 10_000.0,
            discountAmount = 0.0,
            taxRatePercent = 19.0,
            paidAmount = 11_900.0
        )
        assertEquals(0.0, paid.remainingAmount, 0.01)
        assertEquals("PAID", paid.computedStatus)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invoice calculator rejects discount exceeding subtotal`() {
        InvoiceCalculator.calculate(
            subtotal = 500.0,
            discountAmount = 600.0,
            taxRatePercent = 19.0,
            paidAmount = 0.0
        )
    }

    @Test
    fun `rbac policy enforces owner, employee, and custom role boundaries`() {
        assertTrue(RbacPolicy.canAccess("OWNER", null, AppModule.FINANCE, RbacAction.DELETE))
        assertFalse(RbacPolicy.canAccess("EMPLOYEE", null, AppModule.FINANCE, RbacAction.VIEW))
        assertTrue(RbacPolicy.canAccess("EMPLOYEE", null, AppModule.PROJECTS, RbacAction.CREATE))
        assertFalse(RbacPolicy.canAccess("EMPLOYEE", null, AppModule.PROJECTS, RbacAction.DELETE))

        val auditorRole = CustomRole(
            name = "Financial Auditor",
            allowedModules = listOf(AppModule.FINANCE.key, AppModule.REPORTS.key),
            canView = true,
            canCreate = false,
            canEdit = false,
            canDelete = false,
            canExport = true,
            canApprove = false
        )
        assertTrue(RbacPolicy.canAccess("EMPLOYEE", auditorRole, AppModule.FINANCE, RbacAction.VIEW))
        assertTrue(RbacPolicy.canAccess("EMPLOYEE", auditorRole, AppModule.REPORTS, RbacAction.EXPORT))
        assertFalse(RbacPolicy.canAccess("EMPLOYEE", auditorRole, AppModule.FINANCE, RbacAction.EDIT))
        assertFalse(RbacPolicy.canAccess("EMPLOYEE", auditorRole, AppModule.HR, RbacAction.VIEW))
    }

    @Test
    fun `qr code generator builds deterministic iso matrix with finder patterns`() {
        val m1 = QrCodeGenerator.encodeMatrix("raed://verify?token=RAED-DOC-001")
        val m2 = QrCodeGenerator.encodeMatrix("raed://verify?token=RAED-DOC-001")
        assertTrue(m1.size >= 21)
        assertEquals(m1.size, m1[0].size)
        // Top-left finder center (3,3) and outer ring (0,0) must be dark
        assertTrue(m1[0][0])
        assertTrue(m1[3][3])
        // Determinism check
        for (y in m1.indices) {
            assertArrayEquals(m1[y], m2[y])
        }
    }

    @Test
    fun `document exporter creates valid pdf, docx, xlsx, csv, and png files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val org = Organization(
            id = "org_test",
            name = "مؤسسة رائد النموذجية",
            city = "الجزائر",
            country = "الجزائر",
            taxId = "NIF-998877",
            currency = "DZD"
        )
        val doc = DocumentRecord(
            id = "doc_1",
            orgId = "org_test",
            orgName = org.name,
            docType = "INVOICE",
            refNumber = "TEST-INV-01",
            title = "فاتورة اختبار",
            partyName = "شركة الأفق",
            amountDzd = 25000.0,
            currency = "DZD",
            status = "VALID",
            verificationToken = "RAED-TEST-QR-01",
            issuedDateLabel = "2026-12-10",
            bodyContent = "خدمات استشارية وتطوير برمجيات"
        )

        val pdfFile = DocumentExporter.exportPdf(context, doc, org)
        assertTrue(pdfFile.exists() && pdfFile.length() > 100)
        assertEquals("%PDF", pdfFile.readBytes().copyOf(4).toString(Charsets.US_ASCII))

        val docxFile = DocumentExporter.exportDocx(context, doc, org)
        assertTrue(docxFile.exists() && docxFile.length() > 100)
        ZipFile(docxFile).use { zip ->
            assertTrue(zip.getEntry("word/document.xml") != null)
            assertTrue(zip.getEntry("[Content_Types].xml") != null)
        }

        val xlsxFile = DocumentExporter.exportXlsx(
            context,
            "TEST_REPORT",
            listOf("المؤشر", "القيمة"),
            listOf(listOf("الإيرادات", "25000"))
        )
        assertTrue(xlsxFile.exists() && xlsxFile.length() > 100)
        ZipFile(xlsxFile).use { zip ->
            assertTrue(zip.getEntry("xl/workbook.xml") != null)
            assertTrue(zip.getEntry("xl/worksheets/sheet1.xml") != null)
        }

        val csvFile = DocumentExporter.exportCsv(
            context,
            "TEST_CSV",
            listOf("المرجع", "المبلغ"),
            listOf(listOf("INV-01", "25000"))
        )
        val csvBytes = csvFile.readBytes()
        assertEquals(0xEF.toByte(), csvBytes[0])
        assertEquals(0xBB.toByte(), csvBytes[1])
        assertEquals(0xBF.toByte(), csvBytes[2])

        val pngFile = DocumentExporter.exportPng(context, doc, org)
        assertTrue(pngFile.exists() && pngFile.length() > 100)
    }

    @Test
    fun `localization handles arabic rtl and english french ltr cleanly`() {
        assertTrue(AppLanguage.AR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
        assertFalse(AppLanguage.FR.isRtl)
        assertEquals("RAED – رائد", stringsFor(AppLanguage.AR).appTitle)
        assertEquals("Executive Dashboard", stringsFor(AppLanguage.EN).dashboard)
        assertEquals("Tableau de bord", stringsFor(AppLanguage.FR).dashboard)
    }
}
