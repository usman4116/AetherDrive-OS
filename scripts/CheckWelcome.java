import java.io.File;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

/** The Pixel 2 screenshot must contain white Toyota emblem pixels between the two text lines. */
class CheckWelcome {
  public static void main(String[] args) throws Exception {
    BufferedImage image=ImageIO.read(new File(args[0]));
    int w=image.getWidth(),h=image.getHeight(),count=0;
    for(int y=h*39/100;y<h*50/100;y++)
      for(int x=w*30/100;x<w*70/100;x++)
        if((image.getRGB(x,y)>>16 & 255)>215)count++;
    if(count<w*h/700)throw new AssertionError("Missing welcome emblem, pixels="+count);
    System.out.println("PASS welcome emblem pixels="+count);
  }
}
