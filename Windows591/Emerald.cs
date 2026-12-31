using System.Windows;
using System.Windows.Markup;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
static class Emerald {
 const string Skin="""
<ResourceDictionary xmlns="http://schemas.microsoft.com/winfx/2006/xaml/presentation" xmlns:x="http://schemas.microsoft.com/winfx/2006/xaml">
 <ControlTemplate x:Key="Hit" TargetType="RepeatButton"><Border Background="Transparent"/></ControlTemplate>
 <Style x:Key="Handle" TargetType="Thumb">
  <Setter Property="Template"><Setter.Value><ControlTemplate TargetType="Thumb">
   <Border Name="pill" Background="#41886D" CornerRadius="6" Margin="4,2"/>
   <ControlTemplate.Triggers>
    <Trigger Property="IsMouseOver" Value="True"><Setter TargetName="pill" Property="Background" Value="#63C9A3"/></Trigger>
    <Trigger Property="IsDragging" Value="True"><Setter TargetName="pill" Property="Background" Value="#88E7BF"/></Trigger>
    <Trigger Property="Tag" Value="Side"><Setter TargetName="pill" Property="Margin" Value="2,4"/></Trigger>
   </ControlTemplate.Triggers>
  </ControlTemplate></Setter.Value></Setter>
 </Style>
 <Style TargetType="ScrollBar">
  <Setter Property="Width" Value="16"/><Setter Property="Height" Value="Auto"/>
  <Setter Property="Template"><Setter.Value><ControlTemplate TargetType="ScrollBar">
   <Grid Background="#0C1914">
    <Track Name="PART_Track" IsDirectionReversed="True" Orientation="{TemplateBinding Orientation}">
     <Track.DecreaseRepeatButton><RepeatButton Name="dec" Command="ScrollBar.PageUpCommand" Template="{StaticResource Hit}"/></Track.DecreaseRepeatButton>
     <Track.Thumb><Thumb Name="grip" Style="{StaticResource Handle}"/></Track.Thumb>
     <Track.IncreaseRepeatButton><RepeatButton Name="inc" Command="ScrollBar.PageDownCommand" Template="{StaticResource Hit}"/></Track.IncreaseRepeatButton>
    </Track>
   </Grid>
   <ControlTemplate.Triggers>
    <Trigger Property="Orientation" Value="Horizontal">
     <Setter TargetName="PART_Track" Property="IsDirectionReversed" Value="False"/>
     <Setter TargetName="grip" Property="Tag" Value="Side"/>
     <Setter TargetName="dec" Property="Command" Value="ScrollBar.PageLeftCommand"/>
     <Setter TargetName="inc" Property="Command" Value="ScrollBar.PageRightCommand"/>
    </Trigger>
   </ControlTemplate.Triggers>
  </ControlTemplate></Setter.Value></Setter>
  <Style.Triggers><Trigger Property="Orientation" Value="Horizontal"><Setter Property="Height" Value="16"/><Setter Property="Width" Value="Auto"/></Trigger></Style.Triggers>
 </Style>
 <Style TargetType="ScrollViewer">
  <Setter Property="Template"><Setter.Value><ControlTemplate TargetType="ScrollViewer">
   <Grid Background="{TemplateBinding Background}">
    <Grid.ColumnDefinitions><ColumnDefinition/><ColumnDefinition Width="Auto"/></Grid.ColumnDefinitions>
    <Grid.RowDefinitions><RowDefinition/><RowDefinition Height="Auto"/></Grid.RowDefinitions>
    <Border Grid.Row="1" Grid.Column="1" Background="#0C1914"/>
    <ScrollContentPresenter Name="PART_ScrollContentPresenter" Content="{TemplateBinding Content}" ContentTemplate="{TemplateBinding ContentTemplate}" CanContentScroll="{TemplateBinding CanContentScroll}" Margin="{TemplateBinding Padding}"/>
    <ScrollBar Grid.Column="1" Name="PART_VerticalScrollBar" Orientation="Vertical" Style="{StaticResource {x:Type ScrollBar}}" Maximum="{TemplateBinding ScrollableHeight}" ViewportSize="{TemplateBinding ViewportHeight}" Value="{Binding VerticalOffset,RelativeSource={RelativeSource TemplatedParent},Mode=OneWay}" Visibility="{TemplateBinding ComputedVerticalScrollBarVisibility}"/>
    <ScrollBar Grid.Row="1" Name="PART_HorizontalScrollBar" Orientation="Horizontal" Style="{StaticResource {x:Type ScrollBar}}" Maximum="{TemplateBinding ScrollableWidth}" ViewportSize="{TemplateBinding ViewportWidth}" Value="{Binding HorizontalOffset,RelativeSource={RelativeSource TemplatedParent},Mode=OneWay}" Visibility="{TemplateBinding ComputedHorizontalScrollBarVisibility}"/>
   </Grid>
  </ControlTemplate></Setter.Value></Setter>
 </Style>
 <Style TargetType="Slider">
  <Setter Property="IsMoveToPointEnabled" Value="True"/>
  <Setter Property="Template"><Setter.Value><ControlTemplate TargetType="Slider">
   <Grid Height="32" Background="Transparent">
    <Border Height="4" Margin="5,0" CornerRadius="2" Background="#3D695B"/>
    <Track Name="PART_Track">
     <Track.DecreaseRepeatButton><RepeatButton Command="Slider.DecreaseLarge" Template="{StaticResource Hit}"/></Track.DecreaseRepeatButton>
     <Track.Thumb><Thumb Width="17" Height="17"><Thumb.Template><ControlTemplate TargetType="Thumb"><Ellipse Fill="#6EE1B4" Stroke="#DAFFF0"/></ControlTemplate></Thumb.Template></Thumb></Track.Thumb>
     <Track.IncreaseRepeatButton><RepeatButton Command="Slider.IncreaseLarge" Template="{StaticResource Hit}"/></Track.IncreaseRepeatButton>
    </Track>
   </Grid>
  </ControlTemplate></Setter.Value></Setter>
 </Style>
</ResourceDictionary>
""";
 internal static void Apply(FrameworkElement e){
  if(!SystemParameters.HighContrast)e.Resources.MergedDictionaries.Add((ResourceDictionary)XamlReader.Parse(Skin));
 }
}
