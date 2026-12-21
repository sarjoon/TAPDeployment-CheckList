package com.uob.tap;

import com.uob.tap.Models.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

@Service
public class PdfReport {
 private static final Color INK = new Color(30, 53, 62);
 private static final Color GREEN = new Color(20, 91, 76);
 private static final Color MUTED = new Color(100, 117, 126);
 private static final Color LINE = new Color(218, 228, 226);
 private static final Color PALE = new Color(242, 247, 245);
 private static final Color WHITE = Color.WHITE;
 private static final ZoneId REPORT_ZONE = ZoneId.of("Asia/Singapore");
 private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss z", Locale.ENGLISH).withZone(REPORT_ZONE);

 public byte[] generate(ChangeEnvelope record) throws IOException {
  try (var document = new PDDocument(); var output = new ByteArrayOutputStream();
       var regularStream = getClass().getResourceAsStream("/fonts/NotoSans-Regular.ttf");
       var boldStream = getClass().getResourceAsStream("/fonts/NotoSans-Bold.ttf")) {
   if (regularStream == null || boldStream == null) throw new IOException("Bundled report fonts missing");
   var regular = PDType0Font.load(document, regularStream);
   var bold = PDType0Font.load(document, boldStream);
   var report = new Layout(document, regular, bold, record);
   report.render();
   report.close();
   report.decoratePages();
   document.getDocumentInformation().setTitle("TAP deployment change report - " + record.data().ticketId);
   document.getDocumentInformation().setSubject("Component impact, regression evidence and environment verification");
   document.save(output);
   return output.toByteArray();
  }
 }

 private static class Layout implements AutoCloseable {
  private static final float M = 40, W = PDRectangle.A4.getWidth() - 80, TOP = 774, BOTTOM = 60;
  private static final float BODY = 8.5f, LEADING = 12, PAD = 7;
  private final PDDocument document;
  private final PDType0Font regular, bold;
  private final ChangeEnvelope record;
  private final ChangeForm data;
  private final String generated = DATE.format(Instant.now());
  private final Map<String,String> refs = new LinkedHashMap<>();
  private PDPageContentStream stream;
  private float y;
  private String currentSection = "";

  Layout(PDDocument document, PDType0Font regular, PDType0Font bold, ChangeEnvelope record) throws IOException {
   this.document = document; this.regular = regular; this.bold = bold; this.record = record; this.data = record.data();
   for (int n=0; n<data.manifest.size(); n++) refs.put(data.manifest.get(n).componentId, String.format("C%02d", n+1));
   page();
  }

  void render() throws IOException {
   title("Deployment change report");
   textBlock(value(data.title), bold, 13, INK, W, 18);
   gap(7);
   textBlock("A traceable record of the change, its consumers and the deployed component state.", regular, 9, MUTED, W, 13);
   gap(15);
   metadata();
   gap(13);
   summaryCards();
   gap(16);

   section("01", "Change summary");
   field("Problem / implementation requirement", data.summary);
   field("Expected behaviour", data.expectedBehavior);
   field("Risk assessment", data.risk + (blank(data.riskReason) ? "" : " - " + data.riskReason));

   section("02", "Component manifest");
   note("Use the component reference throughout this report to connect deployment objects, regression coverage and target verification.");
   List<List<String>> manifestRows = new ArrayList<>();
   for (var c : data.manifest) manifestRows.add(row(ref(c.componentId), c.name + (c.shared ? "\nShared" : "\nInstrument-specific"), c.type, c.action, c.version));
   table(row("Ref.", "Exact component", "Type", "Action", "Expected version"), widths(37, 177, 95, 60, W-369), manifestRows, Set.of());
   for (var c : data.manifest) {
    detailBlock(ref(c.componentId) + "  " + c.name, List.of(
     row("Catalogue reference", c.componentId), row("Technical change", c.description),
     row("Package file / object entry", c.packageFile), row("Deploy order", String.valueOf(c.deployOrder)),
     row("Dependencies / prerequisites", c.dependencies), row("Earlier fixes to preserve", c.preservedFixes),
     row("Deployment / post-deployment steps", c.deploymentSteps), row("Backup / rollback procedure", c.rollback),
     row("Unit-test evidence", c.unitTestEvidence), row("Packaged?", c.packaged),
     row("Packaging / prerequisite evidence", c.packageEvidence)));
   }

   section("03", "Impact and regression coverage");
   field("Scope / unknown dependencies", data.impactNotes);
   List<List<String>> impacts = new ArrayList<>();
   for (var i : data.impacts) impacts.add(row(ref(i.componentId), i.instrument, i.module + "\n" + i.flow,
     i.required ? "Required" : "Excluded", i.result));
   table(row("Ref.", "Instrument", "Module / business flow", "Coverage", "Result"),
     widths(37, 105, 205, 76, W-423), impacts, Set.of());
   int impactIndex=0;
   for (var i : data.impacts) {
    detailBlock("R" + String.format("%02d", ++impactIndex) + "  " + ref(i.componentId) + " / " + i.instrument + " / " + i.flow, List.of(row("Dependency / impact evidence", i.reason), row("Test IDs / expected result", i.testIds),
      row("QA owner / exclusion approver", i.owner), row("Result evidence", i.evidence),
      row("Exclusion reason / approval", i.required && blank(i.exclusion) ? "Not applicable - regression required" : i.exclusion)));
   }

   section("04", "Packaging and handover checklist");
   note("A Yes or N/A result must be supported by the recorded evidence or an explanation.");
   List<List<String>> checks = new ArrayList<>();
   for (var c : data.checks) checks.add(row(c.label, c.result, c.evidence));
   table(row("Control", "Result", "Evidence / N/A explanation"), widths(234, 64, W-298), checks, Set.of());

   section("05", "Environment deployment verification");
   note("Rows retain deployment attempts in the recorded order. The last attempt for each environment/component is the current verification. ABSENT means a deleted object was verified as removed.");
   List<List<String>> deployments = new ArrayList<>();
   for (int n=0; n<data.deployments.size(); n++) {
    var d=data.deployments.get(n);
    deployments.add(row("D"+String.format("%02d",n+1), d.environment, ref(d.componentId), d.expectedVersion, d.actualVersion, d.status));
   }
   table(row("Attempt", "Environment", "Ref.", "Expected", "Actual", "Status"), widths(48, 100, 37, 109, 109, W-403), deployments, Set.of());
   int deploymentIndex=0;
   for (var d : data.deployments) {
    detailBlock("D"+String.format("%02d",++deploymentIndex)+"  "+d.environment+" / "+ref(d.componentId), List.of(
      row("Deployment attempt ID", d.attemptId), row("Package revision", d.packageRevision),
      row("Before deployment version", d.beforeVersion), row("Verifier / verified at", joined(d.verifier, d.verifiedAt)),
      row("Verification method / evidence", d.evidence), row("Backup / restore reference", d.backupReference),
      row("Post-deployment / smoke result", d.postDeployment)));
   }

   section("06", "Review and sign-offs");
   table(row("Responsibility", "Recorded attestation - name, date and evidence"),
     widths(151,W-151), List.of(row("Development",data.developmentSignoff),
       row("Packaging review",data.packagingSignoff),row("QA",data.qaSignoff),row("Release authority",data.releaseSignoff)), Set.of(0));
   gap(9);
   field("Exceptions / risks / approval", data.exceptionNotes);
   gap(9);
   note("Sign-offs are user-entered attestations. This report records supplied evidence; it does not independently inspect TAP environments.");
  }

  private void metadata() throws IOException {
   table(null, widths(96,161,96,W-353), List.of(
    row("Ticket / defect",data.ticketId,"Release / package",data.releaseId),
    row("Change type",data.type,"Primary instrument",data.primaryInstrument),
    row("Development owner",data.developer,"QA owner",data.qaOwner),
    row("Technical reviewer",data.reviewer,"TAP version / patch",data.tapVersion),
    row("Entity / country",data.entity,"Catalogue revision",Long.toString(data.catalogueRevision)),
    row("Source reference",data.sourceReference,"Record / revision","#"+record.id()+" / "+record.version()),
    row("Created",date(record.createdAt()),"Last saved",date(record.updatedAt()))), Set.of(0,2));
  }

  private void summaryCards() throws IOException {
   ensure(53);
   int consumers = data.impacts.size();
   long passed = data.impacts.stream().filter(i->i.required&&"Passed".equals(i.result)).count();
   long required = data.impacts.stream().filter(i->i.required).count();
   long environments = data.deployments.stream().map(d->d.environment).distinct().count();
   String[] labels = {"COMPONENTS", "IMPACT ASSESSMENTS", "REQUIRED TESTS PASSED", "ENVIRONMENTS"};
   String[] values = {String.valueOf(data.manifest.size()),String.valueOf(consumers),passed+" / "+required,String.valueOf(environments)};
   float cardWidth=(W-18)/4;
   for(int n=0;n<4;n++){
    float x=M+n*(cardWidth+6);
    fill(x,y-50,cardWidth,50,PALE);
    text(labels[n],x+9,y-13,regular,6.5f,MUTED);
    text(values[n],x+9,y-37,bold,17,GREEN);
   }
   y-=50;
  }

  private void title(String title) throws IOException {
   ensure(40);
   textBlock(title,bold,23,INK,W,29);
   gap(6);
  }

  private void section(String number,String title) throws IOException {
   if(y-160<BOTTOM)page();
   gap(18);
   currentSection=title;
   fill(M,y-26,W,26,GREEN);
   text(number,M+10,y-17,bold,9,WHITE);
   text(title,M+35,y-17,bold,11,WHITE);
   y-=37;
  }

  private void subheading(String title) throws IOException {
   ensure(76);
   gap(12);
   textBlock(title,bold,10,GREEN,W,14);
   gap(6);
  }

  private void field(String label,String value) throws IOException {
   ensure(44);
   textBlock(label,bold,9,INK,W,13);
   textBlock(value(value),regular,9,MUTED,W,13);
   gap(10);
  }

  private void note(String text) throws IOException {
   textBlock(text,regular,8,MUTED,W,11);
   gap(9);
  }

  private void detailBlock(String title,List<List<String>> rows) throws IOException {
   float total=38;
   for(var cells:rows){
    int lines=Math.max(wrap(value(cells.get(0)),bold,BODY,151-2*PAD).size(),
      wrap(value(cells.get(1)),regular,BODY,W-151-2*PAD).size());
    total+=lines*LEADING+2*PAD;
   }
   if(total<TOP-BOTTOM-22)ensure(total);
   subheading(title);
   table(null,widths(151,W-151),rows,Set.of(0));
   gap(5);
  }

  private void table(List<String> headers,float[] widths,List<List<String>> rows,Set<Integer> labelColumns) throws IOException {
   if(rows.isEmpty()){
    note("No entries recorded.");
    return;
   }
   float headerHeight = headers==null?0:height(headers,widths,true);
   ensure(headerHeight+33);
   if(headers!=null)drawHeader(headers,widths,headerHeight);
   int rowIndex=0;
   for(var row:rows){
    List<List<String>> cells=new ArrayList<>();
    for(int c=0;c<widths.length;c++)cells.add(wrap(value(row.get(c)),labelColumns.contains(c)?bold:regular,BODY,widths[c]-2*PAD));
    int lineCount=cells.stream().mapToInt(List::size).max().orElse(1);
    float fullHeight=lineCount*LEADING+2*PAD;
    float freshCapacity=TOP-BOTTOM-headerHeight-(blank(currentSection)?0:20);
    if(fullHeight<=freshCapacity&&y-fullHeight<BOTTOM){
     continuationPage();
     if(headers!=null)drawHeader(headers,widths,headerHeight);
    }
    int offset=0;
    while(offset<lineCount){
     int available=(int)Math.floor((y-BOTTOM-2*PAD)/LEADING);
     if(available<1){
      continuationPage();
      if(headers!=null)drawHeader(headers,widths,headerHeight);
      available=(int)Math.floor((y-BOTTOM-2*PAD)/LEADING);
     }
     int count=Math.min(lineCount-offset,available);
     float rowHeight=count*LEADING+2*PAD;
     float x=M;
     fill(M,y-rowHeight,W,rowHeight,rowIndex%2==0?WHITE:PALE);
     for(int c=0;c<widths.length;c++){
      PDType0Font font=labelColumns.contains(c)?bold:regular;
      for(int line=0;line<count;line++){
       int index=offset+line;
       if(index<cells.get(c).size()){
        String lineText=cells.get(c).get(index);
        Color color=labelColumns.contains(c)?MUTED:statusColor(row.get(c));
        text(lineText,x+PAD,y-PAD-BODY-line*LEADING,font,BODY,color);
       }
      }
      x+=widths[c];
     }
     rule(M,y-rowHeight,M+W,y-rowHeight,LINE);
     y-=rowHeight;
     offset+=count;
     if(offset<lineCount){
      continuationPage();
      if(headers!=null)drawHeader(headers,widths,headerHeight);
     }
    }
    rowIndex++;
   }
   gap(4);
  }

  private void drawHeader(List<String> headers,float[] widths,float h) throws IOException {
   fill(M,y-h,W,h,new Color(228,237,233));
   float x=M;
   for(int c=0;c<headers.size();c++){
    List<String> lines=wrap(headers.get(c),bold,8,widths[c]-2*PAD);
    for(int n=0;n<lines.size();n++)text(lines.get(n),x+PAD,y-PAD-8-n*LEADING,bold,8,GREEN);
    x+=widths[c];
   }
   y-=h;
  }

  private float height(List<String> cells,float[] widths,boolean header)throws IOException {
   int lines=1;
   for(int c=0;c<cells.size();c++)lines=Math.max(lines,wrap(cells.get(c),header?bold:regular,header?8:BODY,widths[c]-2*PAD).size());
   return lines*LEADING+2*PAD;
  }

  private void textBlock(String text,PDType0Font font,float size,Color color,float width,float leading)throws IOException {
   for(String line:wrap(text,font,size,width)){
    if(y-leading<BOTTOM)continuationPage();
    text(line,M,y-size,font,size,color);
    y-=leading;
   }
  }

  private List<String> wrap(String input,PDType0Font font,float size,float width)throws IOException {
   var lines=new ArrayList<String>();
   for(String paragraph:(input==null?"":input).split("\\R",-1)){
    String safe=safe(paragraph,font);
    var current=new StringBuilder();
    for(int code:safe.codePoints().toArray()){
     String next=new String(Character.toChars(code));
     if(font.getStringWidth(current+next)/1000*size>width&&current.length()>0){
      int lastSpace=current.lastIndexOf(" ");
      if(lastSpace>0){
       lines.add(current.substring(0,lastSpace).stripTrailing());
       String remainder=current.substring(lastSpace+1);current.setLength(0);current.append(remainder);
      }else{lines.add(current.toString());current.setLength(0);}
     }
     current.append(next);
    }
    lines.add(current.toString().stripTrailing());
   }
   return lines;
  }

  private String safe(String input,PDType0Font font){
   var result=new StringBuilder();
   input.codePoints().forEach(code->{
    String character=Character.isISOControl(code)?" ":new String(Character.toChars(code));
    try{font.encode(character);result.append(character);}catch(Exception unsupported){result.append('?');}
   });
   return result.toString();
  }

  private Color statusColor(String value){
   return switch(value==null?"":value){
    case "Passed","Matched","Yes","FINAL" -> GREEN;
    case "Failed","Missing","Mismatch","No","Blocked" -> new Color(161,57,47);
    case "Pending","Unknown","Not run","DRAFT" -> new Color(147,105,26);
    default -> INK;
   };
  }

  private void continuationPage()throws IOException{
   page();
   if(!blank(currentSection)){
    text(currentSection+" / continued",M,y-9,bold,8,MUTED);y-=22;
   }
  }

  private void page()throws IOException{
   if(stream!=null)stream.close();
   var page=new PDPage(PDRectangle.A4);document.addPage(page);
   stream=new PDPageContentStream(document,page);y=TOP;
  }

  private void ensure(float height)throws IOException{if(y-height<BOTTOM)continuationPage();}
  private void gap(float height){y-=height;}
  private void fill(float x,float y,float w,float h,Color color)throws IOException{stream.setNonStrokingColor(color);stream.addRect(x,y,w,h);stream.fill();}
  private void rule(float x1,float y1,float x2,float y2,Color color)throws IOException{stream.setStrokingColor(color);stream.setLineWidth(.5f);stream.moveTo(x1,y1);stream.lineTo(x2,y2);stream.stroke();}
  private void text(String text,float x,float y,PDType0Font font,float size,Color color)throws IOException{
   stream.beginText();stream.setFont(font,size);stream.setNonStrokingColor(color);stream.newLineAtOffset(x,y);stream.showText(safe(text,font));stream.endText();
  }

  void decoratePages()throws IOException{
   int count=document.getNumberOfPages();
   for(int n=0;n<count;n++){
    try(var decoration=new PDPageContentStream(document,document.getPage(n),PDPageContentStream.AppendMode.APPEND,true)){
     stream=decoration;
     fill(M,801,3,17,GREEN);
     text("TAP DEPLOYMENT CHECKLIST / "+data.status,M+11,808,bold,8,GREEN);
     String risk="RISK: "+value(data.risk).toUpperCase(Locale.ROOT);
     text(risk,M+W-bold.getStringWidth(risk)/1000*8,808,bold,8,MUTED);
     rule(M,793,M+W,793,LINE);
     rule(M,47,M+W,47,LINE);
     String identity="Change #"+record.id()+" / revision "+record.version()+" / "+data.status;
     text(identity,M,33,regular,7,MUTED);
     String pagination="Page "+(n+1)+" of "+count;
     text(pagination,M+W-regular.getStringWidth(pagination)/1000*7,33,regular,7,MUTED);
     text("Generated "+generated,M,20,regular,6.5f,MUTED);
    }
   }
   stream=null;
  }

  private String ref(String id){return refs.getOrDefault(id,value(id));}
  private static boolean blank(String value){return value==null||value.isBlank();}
  private static String value(String value){return blank(value)?"-":value;}
  private static String joined(String first,String second){return value(first)+" / "+value(second);}
  private static String date(String value){try{return DATE.format(Instant.parse(value));}catch(Exception invalid){return value(value);}}
  private static List<String> row(String... cells){return Arrays.asList(cells);}
  private static float[] widths(float... widths){return widths;}
  public void close()throws IOException{if(stream!=null){stream.close();stream=null;}}
 }
}
