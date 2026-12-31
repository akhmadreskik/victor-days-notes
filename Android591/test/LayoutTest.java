package id.victordays.paper;
class LayoutTest {
 public static void main(String[] args) {
  int cases=0;
  for(int w:new int[]{320,360,384,412,480,600,680,720,800,839,840,900,1024,1280,1440,1920})
   for(int h:new int[]{300,360,420,479,480,540,600,800,1280})
    for(boolean compact:new boolean[]{false,true}){
     LibraryLayout l=new LibraryLayout(w,h,compact);
     if(l.overlay!=(w<840||h<480))throw new AssertionError();
     if(l.compact!=(compact&&!l.overlay))throw new AssertionError();
     if(l.available<296||l.sidebar<68||l.sidebar+6>=w)throw new AssertionError();
     if(l.available+2*l.edge+(l.overlay?0:l.sidebar+6)!=w)throw new AssertionError();
     cases++;
    }
  System.out.println("PASS "+cases+" sidebar geometry cases");
 }
}
