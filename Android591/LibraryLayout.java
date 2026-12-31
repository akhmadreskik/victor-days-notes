package id.victordays.paper;
final class LibraryLayout {
 final int sidebar,edge,available;
 final boolean overlay,compact,shortScreen;
 LibraryLayout(int width,int height,boolean preferCompact){
  shortScreen=height<480;
  overlay=width<840||shortScreen;
  compact=!overlay&&preferCompact;
  sidebar=overlay?Math.min(280,Math.max(1,width-48)):compact?72:236;
  edge=width>=840?22:width>=600?16:12;
  available=width-2*edge-(overlay?0:sidebar+6);
 }
}
