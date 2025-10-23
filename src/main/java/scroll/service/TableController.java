package scroll.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class TableController {
    private final List<FileRow> source;
    private List<FileRow> view;
    private int pageSize = 10, pageIndex = 0;

    public TableController(List<FileRow> initial) {
        this.source = new ArrayList<>(Objects.requireNonNull(initial));
        this.view = new ArrayList<>(this.source);
    }

    public void setPageSize(int n){ if(n<=0) throw new IllegalArgumentException(); pageSize=n; clamp(); }

    public void search(String q){
        if(q==null || q.isBlank()){ reset(); return; }
        String s=q.toLowerCase(Locale.ROOT).trim();
        apply(r ->
            (r.id!=null && r.id.toLowerCase().contains(s)) ||
            (r.title!=null && r.title.toLowerCase().contains(s)) ||
            (r.owner!=null && r.owner.toLowerCase().contains(s)) ||
            String.valueOf(r.size).contains(s) ||
            (r.mimeType!=null && r.mimeType.toLowerCase().contains(s))
        );
    }
    public void filterByOwner(String owner){ if(blank(owner)) {reset();return;} String q=owner.toLowerCase(); apply(r->r.owner!=null && r.owner.toLowerCase().contains(q)); }
    public void filterByMimePrefix(String pref){ if(blank(pref)){reset();return;} String q=pref.toLowerCase(); apply(r->r.mimeType!=null && r.mimeType.toLowerCase().startsWith(q)); }
    public void sort(Comparator<FileRow> c){ view.sort(c); clamp(); }

    public int pageCount(){ return (view.size()+pageSize-1)/pageSize; }
    public int pageIndex(){ return pageIndex; }
    public int pageSize(){ return pageSize; }
    public boolean nextPage(){ if(pageIndex+1<pageCount()){pageIndex++;return true;} return false; }
    public boolean prevPage(){ if(pageIndex>0){pageIndex--;return true;} return false; }
    public void goToPage(int z){ pageIndex=Math.max(0, Math.min(z, Math.max(0, pageCount()-1))); }

    public List<FileRow> currentPage(){
        int from=pageIndex*pageSize, to=Math.min(from+pageSize, view.size());
        if(from>=to) return Collections.emptyList();
        return view.subList(from,to);
    }
    public int totalCount(){ return view.size(); }

    public void reset(){ view=new ArrayList<>(source); pageIndex=0; }

    private void apply(Predicate<FileRow> p){ view=source.stream().filter(p).collect(Collectors.toList()); pageIndex=0; }
    private void clamp(){ if(pageIndex>=pageCount()) pageIndex=Math.max(0, pageCount()-1); }
    private static boolean blank(String s){ return s==null || s.isBlank(); }
}
