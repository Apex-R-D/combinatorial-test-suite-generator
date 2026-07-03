package constraints_ieee;
import java.util.Arrays;


public class PairGenerator {
    
        private int[] value;
	private CombinationGenerator x;
	private int[] pairGenerated;
	private int count=0;
	private int strength;
	private long[] baseValue;
	private int totalPair;
	
	public PairGenerator()
        {
            
        }
        
        public PairGenerator(int[] value, int strength){
		this.value = value.clone();
		this.strength = strength;
		x = new CombinationGenerator (value.length, strength);
		baseValue = new long[strength];
		baseValue[strength-1]=1;
		generateNewPair(); //generate first pair 01
		
	}
	
	public int[] generateNewPair(){
		if(x.hasMore()){
                    
			int i;
			totalPair=1;
			
			pairGenerated = x.getNext(); 
			
			for(i=strength-2;i>=0;i--){ 
				baseValue[i]= value[pairGenerated[i+1]]*baseValue[i+1];
                      	}
			
			
			for(i=0;i<strength;i++){
				totalPair = totalPair * value[pairGenerated[i]];
                           }
			
			count=0;
		
		}
                return pairGenerated;
        }
	
	public boolean hasMore(){
		if(!x.hasMore() && count == totalPair){
			return false;
		}
		
		return true;
	}
	
	public int[] getNext(){
		int[] result = new int[value.length];
		int[] decodedResult = new int[strength];
		int i;
		long tempCount = (long)count;
                //put 0 for uncovered value
	        for(i=0;i<result.length;i++){
			result[i]= -1; //-1
		}
		
		for(i=0;i<strength;i++){
			decodedResult[i]= (int)(tempCount / baseValue[i]);
			tempCount = tempCount % baseValue[i];
    		}
		
		for(i=0;i<strength;i++){
			result[pairGenerated[i]]= decodedResult[i];
		}
		
		count++;
		
		if(count==totalPair)generateNewPair();
		
		return result;
	}

	public int getTotalPair(){
		return totalPair;
	}
        
}


    

