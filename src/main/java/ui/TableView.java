package ui;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import scroll.service.FileRow;
import scroll.service.TableController;



public class TableView {
    public static void printTable(List<String[]> rows){
        String[] headers={"ID","Title","Owner","Size","Type"};
        int cols=headers.length, widths[]=new int[cols];
        for(int i=0;i<cols;i++) widths[i]=headers[i].length();
        for(String[] r:rows) for(int i=0;i<cols;i++) widths[i]=Math.max(widths[i], r[i]==null?0:r[i].length());
        StringBuilder fmt=new StringBuilder();
        for(int i=0;i<cols;i++){ if(i>0) fmt.append(" | "); fmt.append("%-").append(widths[i]).append("s"); }
        fmt.append("%n");
        String format=fmt.toString();
        String border="=".repeat(Arrays.stream(widths).sum()+3*(cols-1));
        System.out.println(border);
        System.out.printf(format,(Object[])headers);
        System.out.println(border);
        for(String[] row:rows) System.out.printf(format,(Object[])row);
        System.out.println(border);
    }


    public static void renderPage(TableController tc){
        List<String[]> rows = tc.currentPage().stream()
                .map(FileRow::toCells)
                .collect(Collectors.toList());
        printTable(rows); 

        int start = rows.isEmpty()?0: tc.pageIndex()*tc.pageSize()+1;
        int end   = tc.pageIndex()*tc.pageSize()+rows.size();
        System.out.printf("Showing %d–%d of %d (page %d of %d)%n",
                start,end,tc.totalCount(),tc.pageIndex()+1,Math.max(1,tc.pageCount()));
    }
    
}
