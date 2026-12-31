using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Linq;
partial class Desk {
 internal void ManyFolders(){for(int i=1;i<=20;i++)emptyFolders.Add("Folder "+i);Dashboard();}
 static readonly System.Lazy<ImageSource> CastleImage=new(()=>{
   using var stream=new System.IO.MemoryStream(System.Convert.FromBase64String(CastleData));
   var bitmap=new System.Windows.Media.Imaging.BitmapImage();
   bitmap.BeginInit();bitmap.CacheOption=System.Windows.Media.Imaging.BitmapCacheOption.OnLoad;
   bitmap.StreamSource=stream;bitmap.EndInit();bitmap.Freeze();return bitmap;
 });
 FrameworkElement Latveria(){
  var body=new StackPanel();
  var art=new Border{Height=141,CornerRadius=new CornerRadius(22,22,0,0),Background=new ImageBrush(CastleImage.Value){Stretch=Stretch.UniformToFill}};
  RenderOptions.SetBitmapScalingMode(art,BitmapScalingMode.HighQuality);
  body.Children.Add(art);
  var books=data.Books.Where(b=>!b.Erased&&b.Deleted==0).ToList();
  var count=Label($"{books.Count} buku    ·    {books.Sum(b=>b.Pages.Count)} halaman",gold,13);
  count.HorizontalAlignment=HorizontalAlignment.Center;count.Margin=new Thickness(0,11,0,13);count.FontWeight=FontWeights.SemiBold;body.Children.Add(count);
  var border=new Border{Child=body,CornerRadius=new CornerRadius(22),Background=Hex("0C241E"),Margin=new Thickness(14,18,6,12),Width=188,HorizontalAlignment=HorizontalAlignment.Left};
  return border;
 }
}
