package id.victordays.paper;
final class LetterFit {
 // Rows: left, top, right, bottom, estimated slant; output dx, dy, scaleY, shear, pivotX, pivotY, scaleX.
 static float limit(float x,float cap){return x < -cap ? -cap : x>cap ? cap : x;}
 static float abs(float x){return x<0?-x:x;}
 static float median(float[] a,int n){
  for(int i=1;i<n;i++){float v=a[i];int j=i;while(j>0&&a[j-1]>v){a[j]=a[j-1];j--;}a[j]=v;}
  return (a[n/2]+a[(n-1)/2])*.5f;
 }
 static boolean arrange(float[][] p,int mode){
  int n=p.length;if(n<3||n>192||mode<2)return false;
  float[] heights=new float[n],bottoms=new float[n],slants=new float[n];int[] order=new int[n];int count=0;
  for(int i=0;i<n;i++){
   float[] q=p[i];float h=q[3]-q[1],w=q[2]-q[0];if(h>135||w>330||w>55&&h<4)return false;
   int j=i;while(j>0&&p[order[j-1]][0]>q[0]){order[j]=order[j-1];j--;}order[j]=i;
   if(h>=5&&w<4*h){heights[count]=h;bottoms[count]=q[3];slants[count++]=q[4];}
  }
  if(count<3)return false;
  float H=median(heights,count),line=median(bottoms,count),lean=limit(median(slants,count),.18f);
  float strength=mode==3?.94f:.67f;
  int groups=0;float previous=0,shift=0;
  for(int start=0;start<n;){
   int stop=start+1;float[] first=p[order[start]];float l=first[0],r=first[2],top=first[1],bot=first[3];
   while(stop<n){
    float[] q=p[order[stop]];if(q[0]>r+.035f*H)break;
    if(q[2]>r)r=q[2];if(q[1]<top)top=q[1];if(q[3]>bot)bot=q[3];stop++;
   }
   float h=bot-top,gap=l-previous;
   if(h>H*2.1f||h>H*.55f&&abs(bot-line)>H*.62f)return false;
   if(h>=H*.62f&&h<=H*1.65f&&r-l<4*H&&abs(bot-line)<H*.5f){
    if(groups>0&&gap<.56f*H)shift=limit(shift+strength*limit(H*.17f-gap,.16f*H),.34f*H);
    else shift=0;
    float dy=strength*limit(line-bot,H*.32f);
    float sy=1+strength*limit(H/h-1,.19f);
    float shape=(r-l>H*.23f&&r-l<H*1.25f)?strength*limit((H*.57f-(r-l))/H,.09f):0;
    float tilt=strength*limit(lean-first[4],.13f);
    for(int k=start;k<stop;k++){
     float[] q=p[order[k]];q[5]=shift;q[6]=dy;q[7]=sy;q[8]=tilt;q[9]=(l+r)*.5f;q[10]=bot;q[11]=1+shape;
    }
    groups++;
   }else shift=0;
   previous=r;start=stop;
  }
  return groups>=3;
 }
}
