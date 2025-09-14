package com.example.demo.controller;

import com.example.demo.dto.InvoiceDto;
import com.example.demo.dto.InvoiceItemDto;
import com.example.demo.service.InvoiceService;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.util.List;

@RestController
@RequestMapping("/api/invoices")
@CrossOrigin(origins = "http://localhost:4200")
public class InvoiceController {

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    @GetMapping("/ping")
    public ResponseEntity<String> ping() {
        return ResponseEntity.ok("pong");
    }

    @PostMapping
    public ResponseEntity<?> createInvoice(@RequestBody InvoiceDto dto) {
        if (dto == null || dto.invoiceNo == null || dto.invoiceNo.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "invoiceNo required"));
        }
        long id = service.saveInvoice(dto);
        return ResponseEntity.status(201).body(java.util.Map.of("id", id));
    }

    @GetMapping("/search")
    public ResponseEntity<List<InvoiceDto>> search(
            @RequestParam(value = "invoiceNo", required = false) String invoiceNo,
            @RequestParam(value = "lrNo", required = false) String lrNo) {
        List<InvoiceDto> results = service.searchInvoices(invoiceNo, lrNo);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceDto> getInvoice(@PathVariable("id") Long id) {
        InvoiceDto dto = service.getInvoiceById(id);
        if (dto == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(dto);
    }

    // HTML preview endpoint (use in browser to verify HTML before PDFing)
    @GetMapping("/{id}/print")
    public ResponseEntity<String> getInvoiceHtmlForPrint(@PathVariable("id") Long id) {
        InvoiceDto dto = service.getInvoiceById(id);
        if (dto == null) return ResponseEntity.notFound().build();
//        String html = buildInvoiceHtml(dto);
        String html = buildInvoiceHtml();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_HTML);
        return ResponseEntity.ok().headers(headers).body(html);
    }
//
//    private String buildInvoiceHtml(InvoiceDto dto) {
//        java.util.function.Function<String, String> esc = s -> {
//            if (s == null) return "";
//            return s.replace("&", "&amp;")
//                    .replace("<", "&lt;")
//                    .replace(">", "&gt;")
//                    .replace("\"", "&quot;")
//                    .replace("'", "&#39;")
//                    .replace("\n", "<br/>");
//        };
//
//        StringBuilder itemsHtml = new StringBuilder();
//        itemsHtml.append("<table style='width:100%;border-collapse:collapse;font-size:12px;margin-top:8px;'>");
//        itemsHtml.append("<thead><tr>")
//                .append("<th style='border:1px solid #000;padding:6px;width:6%;text-align:center;'>S.NO</th>")
//                .append("<th style='border:1px solid #000;padding:6px;text-align:left;'>DESCRIPTION OF GOODS / SERVICES</th>")
//                .append("<th style='border:1px solid #000;padding:6px;width:18%;text-align:right;'>AMOUNT</th>")
//                .append("</tr></thead><tbody>");
//
//        // if you store one summary row for charges, otherwise iterate items
//        if (dto.items != null && !dto.items.isEmpty()) {
//            int sno = 1;
//            for (InvoiceItemDto it : dto.items) {
//                itemsHtml.append("<tr>")
//                        .append("<td style='border:1px solid #000;padding:6px;text-align:center;'>").append(sno++).append("</td>")
//                        .append("<td style='border:1px solid #000;padding:6px;'>")
//                            .append("<div><strong>LR No:</strong> ").append(esc.apply(it.lrNo)).append(" &nbsp; <strong>Date:</strong> ").append(esc.apply(it.lrDate == null ? "" : it.lrDate.toString())).append("</div>")
//                            .append("<div><strong>From:</strong> ").append(esc.apply(it.fromLocation)).append(" &nbsp; <strong>To:</strong> ").append(esc.apply(it.toLocation)).append("</div>")
//                            .append("<div>").append(esc.apply(it.goodsDescription)).append("</div>")
//                            .append("<div><strong>Pkgs:</strong> ").append(it.packageCount == null ? "" : it.packageCount).append(" ").append(esc.apply(it.packageType)).append("</div>")
//                            .append("<div><strong>Vehicle:</strong> ").append(esc.apply(it.vehicleNumber)).append(" (").append(esc.apply(it.vehicleType)).append(")</div>")
//                        .append("</td>")
//                        .append("<td style='border:1px solid #000;padding:6px;text-align:right;'>").append(it.amount == null ? "" : it.amount.toString()).append("</td>")
//                        .append("</tr>");
//            }
//        } else {
//            // fallback single summary row (common for transporter invoices)
//            itemsHtml.append("<tr>")
//                    .append("<td style='border:1px solid #000;padding:6px;text-align:center;'>1</td>")
//                    .append("<td style='border:1px solid #000;padding:6px;'>Transportation Charges</td>")
//                    .append("<td style='border:1px solid #000;padding:6px;text-align:right;'>").append(dto.totalAmount == null ? "" : dto.totalAmount.toString()).append("</td>")
//                    .append("</tr>");
//        }
//        itemsHtml.append("</tbody></table>");
//
//        // bank and footer block
//        String bankHtml = "<div style='margin-top:8px;font-size:12px;'>"
//                + "<strong>Company Bank Details</strong><br/>"
//                + "Bank Name : " + esc.apply(dto.bankName) + "<br/>"
//                + "A/C No : " + esc.apply(dto.bankAccount) + "<br/>"
//                + "Branch : " + esc.apply(dto.bankBranch) + " &nbsp; IFSC : " + esc.apply(dto.bankIfsc)
//                + "</div>";
//
//        // top header common block (company + GST)
//        String headerHtml = "<div style='width:100%;display:flex;justify-content:space-between;align-items:flex-start;'>"
//                + "<div style='font-weight:700;font-size:16px;'>SHRIRAM LOGISTICS</div>"
//                + "<div style='text-align:right;font-size:12px;'>State: Tamil Nadu<br/>GSTIN: 33AJBPM6638G1ZA<br/>PAN: AJBPM6638G</div>"
//                + "</div>"
//                + "<div style='font-size:12px;margin-top:6px;'>No : 96, Alphaa Tower, Armenian Street, Chennai - 600 001.<br/>Contact No : 044 - 4213 3684 &nbsp; E-Mail : shriramlogics@gmail.com</div>";
//
//        // party block (client details)
//        String partyHtml = "<div style='border:1px solid #000;padding:8px;margin-top:10px;'>"
//                + "<strong>INVOICE</strong><br/>"
//                + "<div style='margin-top:6px;'><strong>" + esc.apply(dto.partyName) + "</strong><br/>" 
//                + esc.apply(dto.partyAddress) + "<br/>GST NO: " + esc.apply(dto.partyGst) + "</div>"
//                + "</div>";
//
//        // summary / totals
//        String totalsHtml = "<div style='margin-top:10px;display:flex;justify-content:space-between;align-items:flex-start;'>"
//                + "<div style='width:60%;font-size:12px;'>" + bankHtml + "<br/><div style='margin-top:6px;font-weight:600;'>Declaration: The goods were dispatched as per above details. Kindly payment & oblige.</div></div>"
//                + "<div style='width:35%;font-size:12px;'>"
//                + "<div style='text-align:right;padding:6px;border:1px solid #000;'><strong>TOTAL</strong><br/><span style='font-size:16px;font-weight:700;'>" + (dto.totalAmount == null ? "" : dto.totalAmount.toString()) + "</span></div>"
//                + "<div style='text-align:right;margin-top:6px;'>Amount (in words):<br/>" + esc.apply(dto.amountInWords) + "</div>"
//                + "</div></div>";
//
//        // LR/vehicle footer
//        String lrFooter = "<div style='margin-top:12px;font-size:12px;'>"
//                + "<strong>Vehicle No:</strong> " + esc.apply(dto.vehicleNumber) + " &nbsp; <strong>Vehicle Type:</strong> " + esc.apply(dto.vehicleType) + "<br/>"
//                + "<strong>Invoice No:</strong> " + esc.apply(dto.invoiceNo) + " &nbsp; <strong>Date:</strong> " + esc.apply(dto.invoiceDate == null ? "" : dto.invoiceDate.toString())
//                + "</div>";
//
//        // create two copies (DUPLICATE / ORIGINAL)
//        String copySection = "<div style='width:100%;margin-top:18px;display:flex;gap:20px;'>"
//                + "<div style='width:48%;border:1px dashed #999;padding:8px;'>"
//                + "<div style='font-weight:700;text-align:center;'>DUPLICATE COPY</div>"
//                + headerHtml
//                + partyHtml
//                + itemsHtml.toString()
//                + totalsHtml
//                + lrFooter
//                + "</div>"
//                + "<div style='width:48%;border:1px dashed #999;padding:8px;'>"
//                + "<div style='font-weight:700;text-align:center;'>ORIGINAL COPY</div>"
//                + headerHtml
//                + partyHtml
//                + itemsHtml.toString()
//                + totalsHtml
//                + lrFooter
//                + "</div>"
//                + "</div>";
//
//        // final XHTML wrapper (self-closed meta tag)
//        String html = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
//                + "<!DOCTYPE html>"
//                + "<html xmlns=\"http://www.w3.org/1999/xhtml\">"
//                + "<head>"
//                + "<meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\" />"
//                + "<style>"
//                + "body{font-family: Arial, sans-serif; font-size:12px; color:#111; margin:14px;}"
//                + "@page { size: A4; margin: 10mm 12mm; }"
//                + ".spacer{height:8px;}"
//                + "</style>"
//                + "</head><body>"
//                + copySection
//                + "</body></html>";
//
//        return html;
//    }

    private String buildInvoiceHtml() {
        String html = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<!DOCTYPE html>"
                + "<html xmlns=\"http://www.w3.org/1999/xhtml\">"
                + "<head>"
                + "<meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\" />"
                + "<style>"
                + "body{font-family: Arial, sans-serif; font-size:12px; color:#111; margin:14px;}"
                + "@page { size: A4; margin: 10mm 12mm; }"
                + "table{border-collapse:collapse;width:100%;font-size:12px;}"
                + "th,td{border:1px solid #000;padding:6px;}"
                + "th{text-align:center;}"
                + ".section{margin-top:12px;}"
                + "</style>"
                + "</head><body>"

                // copies container
                + "<div style='width:100%;display:flex;gap:20px;'>"

                // Duplicate copy
                + "<div style='width:48%;border:1px dashed #999;padding:8px;'>"
                + "<div style='font-weight:700;text-align:center;'>DUPLICATE COPY</div>"
                + "<div style='font-weight:700;font-size:16px;'>SHRIRAM LOGISTICS</div>"
                + "<div style='font-size:12px;margin-top:6px;'>No : 96, Alphaa Tower, Armenian Street, Chennai - 600 001.<br/>"
                + "Contact No : 044 - 4213 3684 &nbsp; E-Mail : shriramlogics@gmail.com</div>"
                + "<div style='font-size:12px;margin-top:6px;'>State: Tamil Nadu<br/>GSTIN: 33AJBPM6638G1ZA<br/>PAN: AJBPM6638G</div>"

                + "<div class='section'><strong>INVOICE</strong></div>"
                + "<div class='section'>"
                + "<strong>M/S. BEST POWER EQUIPMENTS (INDIA) PVT. LTD.</strong><br/>"
                + "C-39 GROUND FLOOR, CMDA TRUCK TERMINAL, MADHAVARAM, CHENNAI - 600 110<br/>"
                + "GST NO: 33AABCB6354J1ZR</div>"

                // items
                + "<div class='section'>"
                + "<table>"
                + "<thead><tr>"
                + "<th style='width:6%;'>S.NO</th>"
                + "<th>DESCRIPTION OF GOODS / SERVICES</th>"
                + "<th style='width:18%;'>AMOUNT</th>"
                + "</tr></thead>"
                + "<tbody>"
                + "<tr>"
                + "<td style='text-align:center;'>1</td>"
                + "<td>"
                + "<div><strong>LR No:</strong> LR1234 &nbsp; <strong>Date:</strong> 2025-09-14</div>"
                + "<div><strong>From:</strong> Chennai &nbsp; <strong>To:</strong> Bangalore</div>"
                + "<div>Electronics Equipment</div>"
                + "<div><strong>Pkgs:</strong> 10 Cartons</div>"
                + "<div><strong>Vehicle:</strong> TN09AB1234 (Truck)</div>"
                + "</td>"
                + "<td style='text-align:right;'>25000.00</td>"
                + "</tr>"
                + "<tr>"
                + "<td style='text-align:center;'>2</td>"
                + "<td>"
                + "<div><strong>LR No:</strong> LR5678 &nbsp; <strong>Date:</strong> 2025-09-14</div>"
                + "<div><strong>From:</strong> Chennai &nbsp; <strong>To:</strong> Hyderabad</div>"
                + "<div>Computer Parts</div>"
                + "<div><strong>Pkgs:</strong> 5 Boxes</div>"
                + "<div><strong>Vehicle:</strong> TN10XY7890 (Mini Truck)</div>"
                + "</td>"
                + "<td style='text-align:right;'>15000.00</td>"
                + "</tr>"
                + "</tbody></table>"
                + "</div>"

                // totals & footer
                + "<div class='section' style='display:flex;justify-content:space-between;'>"
                + "<div style='width:60%;font-size:12px;'>"
                + "<strong>Company Bank Details</strong><br/>"
                + "Bank Name : HDFC Bank<br/>"
                + "A/C No : 1234567890<br/>"
                + "Branch : Chennai Main &nbsp; IFSC : HDFC0000123<br/><br/>"
                + "<strong>Declaration:</strong> The goods were dispatched as per above details."
                + "</div>"
                + "<div style='width:35%;font-size:12px;'>"
                + "<div style='text-align:right;border:1px solid #000;padding:6px;'>"
                + "<strong>TOTAL</strong><br/><span style='font-size:16px;font-weight:700;'>40000.00</span></div>"
                + "<div style='text-align:right;margin-top:6px;'>Amount (in words): Forty Thousand Only</div>"
                + "</div></div>"

                + "<div class='section' style='font-size:12px;'>"
                + "<strong>Invoice No:</strong> INV-001 &nbsp; <strong>Date:</strong> 2025-09-14"
                + "</div>"

                + "</div>" // end duplicate

                // Original copy
                + "<div style='width:48%;border:1px dashed #999;padding:8px;'>"
                + "<div style='font-weight:700;text-align:center;'>ORIGINAL COPY</div>"
                + "<div style='font-weight:700;font-size:16px;'>SHRIRAM LOGISTICS</div>"
                + "<div style='font-size:12px;margin-top:6px;'>No : 96, Alphaa Tower, Armenian Street, Chennai - 600 001.<br/>"
                + "Contact No : 044 - 4213 3684 &nbsp; E-Mail : shriramlogics@gmail.com</div>"
                + "<div style='font-size:12px;margin-top:6px;'>State: Tamil Nadu<br/>GSTIN: 33AJBPM6638G1ZA<br/>PAN: AJBPM6638G</div>"

                + "<div class='section'><strong>INVOICE</strong></div>"
                + "<div class='section'>"
                + "<strong>M/S. BEST POWER EQUIPMENTS (INDIA) PVT. LTD.</strong><br/>"
                + "C-39 GROUND FLOOR, CMDA TRUCK TERMINAL, MADHAVARAM, CHENNAI - 600 110<br/>"
                + "GST NO: 33AABCB6354J1ZR</div>"

                // reusing same items table
                + "<div class='section'>"
                + "<table>"
                + "<thead><tr>"
                + "<th style='width:6%;'>S.NO</th>"
                + "<th>DESCRIPTION OF GOODS / SERVICES</th>"
                + "<th style='width:18%;'>AMOUNT</th>"
                + "</tr></thead>"
                + "<tbody>"
                + "<tr>"
                + "<td style='text-align:center;'>1</td>"
                + "<td>Transportation Charges</td>"
                + "<td style='text-align:right;'>40000.00</td>"
                + "</tr>"
                + "</tbody></table>"
                + "</div>"

                + "<div class='section' style='display:flex;justify-content:space-between;'>"
                + "<div style='width:60%;font-size:12px;'>"
                + "<strong>Company Bank Details</strong><br/>"
                + "Bank Name : HDFC Bank<br/>"
                + "A/C No : 1234567890<br/>"
                + "Branch : Chennai Main &nbsp; IFSC : HDFC0000123<br/><br/>"
                + "<strong>Declaration:</strong> The goods were dispatched as per above details."
                + "</div>"
                + "<div style='width:35%;font-size:12px;'>"
                + "<div style='text-align:right;border:1px solid #000;padding:6px;'>"
                + "<strong>TOTAL</strong><br/><span style='font-size:16px;font-weight:700;'>40000.00</span></div>"
                + "<div style='text-align:right;margin-top:6px;'>Amount (in words): Forty Thousand Only</div>"
                + "</div></div>"

                + "<div class='section' style='font-size:12px;'>"
                + "<strong>Invoice No:</strong> INV-001 &nbsp; <strong>Date:</strong> 2025-09-14"
                + "</div>"

                + "</div>" // end original

                + "</div>" // flex container
                + "</body></html>";

        return html;
    }

}
